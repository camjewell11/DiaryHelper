package com.camjewell.diaryhelper.ui;

import com.camjewell.diaryhelper.data.DiaryTask;
import com.camjewell.diaryhelper.logic.DiaryView;
import com.camjewell.diaryhelper.logic.TaskStatus;
import java.awt.BorderLayout;
import javax.swing.Box;
import javax.swing.JPanel;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import net.runelite.api.Skill;
import net.runelite.client.game.SkillIconManager;
import net.runelite.client.ui.PluginPanel;

/**
 * Switches between the diaries, the task search and the skill goals. Only used on the Swing thread.
 */
public class DiaryHelperPanel extends PluginPanel
{
	private final PanelState state;
	private final SkillIconManager icons;
	private final JPanel content = Ui.column();

	private DiaryView view;
	private TaskListView taskList;
	/** Drawing is skipped while the panel is closed and caught up on when it opens. */
	private boolean open;

	public DiaryHelperPanel(PanelState state, SkillIconManager icons)
	{
		this.state = state;
		this.icons = icons;
		setLayout(new BorderLayout());
		add(content, BorderLayout.NORTH);
		// Otherwise everything gets wider in the views that are too short to scroll
		getScrollPane().setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
	}

	public void show(DiaryView view)
	{
		DiaryView old = this.view;
		this.view = view;
		if (old == null || !sameApartFromItems(old, view) || itemsShownChanged(old, view))
		{
			redraw();
		}
	}

	private boolean sameApartFromItems(DiaryView old, DiaryView view)
	{
		// Only a region's own page shows when it was synced
		boolean showsTime = state.getTab() == PanelState.Tab.DIARIES && !state.getRegionId().isEmpty();
		return showsTime ? old.sameApartFromItems(view)
			: old.withoutSyncTimes().sameApartFromItems(view.withoutSyncTimes());
	}

	/** Stops pending work before the panel is thrown away. */
	public void close()
	{
		if (taskList != null)
		{
			taskList.close();
		}
	}

	@Override
	public void onActivate()
	{
		open = true;
		redraw();
	}

	@Override
	public void onDeactivate()
	{
		open = false;
	}

	/** Item counts change constantly, but only show in expanded tasks. */
	private boolean itemsShownChanged(DiaryView old, DiaryView view)
	{
		return view.getRegions().stream()
			.flatMap(region -> region.getTasks().stream())
			.map(DiaryView.TaskView::getTask)
			.filter(task -> state.isExpanded(task.getId()))
			.anyMatch(task -> itemsChanged(task, old, view));
	}

	private static boolean itemsChanged(DiaryTask task, DiaryView old, DiaryView view)
	{
		return TaskDetails.items(task, view.getAccount()).stream().anyMatch(item ->
			!old.getAccount().count(item).equals(view.getAccount().count(item)));
	}

	private void redraw()
	{
		rebuild(false);
	}

	private void rebuild(boolean toTop)
	{
		if (!open || view == null)
		{
			return;
		}
		int scroll = toTop ? 0 : getScrollPane().getVerticalScrollBar().getValue();
		// The task list keeps its controls, and with them the focus of the search field
		boolean keep = state.getTab() == PanelState.Tab.TASKS && taskList != null && taskList.getComponent().getParent() == content;
		if (keep)
		{
			taskList.update(view, this::toggle);
		}
		else
		{
			content.removeAll();
			content.add(tabs());
			content.add(Box.createVerticalStrut(Ui.GAP + 2));
			fill();
		}
		content.revalidate();
		content.repaint();
		// The new height is only known after the layout has run
		SwingUtilities.invokeLater(() -> getScrollPane().getVerticalScrollBar().setValue(scroll));
	}

	private void fill()
	{
		switch (state.getTab())
		{
			case TASKS:
				if (view.getRegions().isEmpty())
				{
					return;
				}
				taskList().update(view, this::toggle);
				content.add(taskList().getComponent());
				break;
			case SKILLS:
				SkillsView.build(content, view, icons, this::openSkill);
				break;
			default:
				DiaryView.RegionView region = view.getRegions().stream()
					.filter(candidate -> candidate.getRegion().getId().equals(state.getRegionId()))
					.findFirst().orElse(null);
				if (region == null)
				{
					OverviewView.build(content, view, this::openRegion, this::openStatus);
				}
				else
				{
					RegionDetailView.build(content, view, region, state, () -> openRegion(""), this::toggle);
				}
		}
	}

	private TaskListView taskList()
	{
		if (taskList == null)
		{
			taskList = new TaskListView(state, view.getRegions(), this::redraw);
		}
		return taskList;
	}

	private JPanel tabs()
	{
		JPanel row = Ui.grid(3);
		row.add(tab("Diaries", PanelState.Tab.DIARIES));
		row.add(tab("Tasks", PanelState.Tab.TASKS));
		row.add(tab("Skills", PanelState.Tab.SKILLS));
		return row;
	}

	private FlatButton tab(String name, PanelState.Tab tab)
	{
		return new FlatButton(name, null, state.getTab() == tab, () -> openTab(tab));
	}

	private void openTab(PanelState.Tab tab)
	{
		// Clicking the open tab again leads back to its start
		if (tab == PanelState.Tab.DIARIES && state.getTab() == tab)
		{
			state.setRegionId("");
		}
		state.setTab(tab);
		content.removeAll();
		rebuild(true);
	}

	private void openRegion(String regionId)
	{
		state.setRegionId(regionId);
		rebuild(true);
	}

	private void openSkill(Skill skill)
	{
		taskList().showSkill(skill);
		openTab(PanelState.Tab.TASKS);
	}

	private void openStatus(TaskStatus status)
	{
		taskList().showStatus(status);
		openTab(PanelState.Tab.TASKS);
	}

	private void toggle(String section)
	{
		state.toggle(section);
		redraw();
	}
}
