package com.camjewell.diaryhelper.ui;

import com.camjewell.diaryhelper.data.DiaryTask;
import com.camjewell.diaryhelper.logic.DiaryView;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import net.runelite.api.Skill;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

/**
 * Switches between the diaries, the task search and the skill goals. Only used on the Swing thread.
 */
public class DiaryHelperPanel extends PluginPanel
{
	private final PanelState state;
	private final JPanel content = Ui.column(ColorScheme.DARK_GRAY_COLOR);

	private DiaryView view;
	private TaskListView taskList;
	/** Drawing is skipped while the panel is closed and caught up on when it opens. */
	private boolean open;

	public DiaryHelperPanel(PanelState state)
	{
		this.state = state;
		setLayout(new BorderLayout());
		add(content, BorderLayout.NORTH);
	}

	public void show(DiaryView view)
	{
		DiaryView old = this.view;
		this.view = view;
		if (old == null || !old.sameApartFromItems(view) || itemsShownChanged(old, view))
		{
			redraw();
		}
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
		return task.getItems().stream().anyMatch(need ->
			!old.getAccount().count(need.getItem()).equals(view.getAccount().count(need.getItem())));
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
			content.add(Box.createVerticalStrut(8));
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
				SkillsView.build(content, view, this::openSkill);
				break;
			default:
				DiaryView.RegionView region = view.getRegions().stream()
					.filter(candidate -> candidate.getRegion().getId().equals(state.getRegionId()))
					.findFirst().orElse(null);
				if (region == null)
				{
					OverviewView.build(content, view, this::openRegion);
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
		JPanel row = new JPanel(new GridLayout(1, 3, 4, 0));
		row.setBackground(ColorScheme.DARK_GRAY_COLOR);
		row.setAlignmentX(Component.LEFT_ALIGNMENT);
		row.add(tab("Diaries", PanelState.Tab.DIARIES));
		row.add(tab("Tasks", PanelState.Tab.TASKS));
		row.add(tab("Skills", PanelState.Tab.SKILLS));
		return row;
	}

	private JLabel tab(String name, PanelState.Tab tab)
	{
		boolean selected = state.getTab() == tab;
		JLabel label = new JLabel(name, SwingConstants.CENTER);
		label.setFont(FontManager.getRunescapeFont());
		label.setForeground(selected ? Color.WHITE : Ui.MUTED);
		label.setOpaque(true);
		label.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		label.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createMatteBorder(0, 0, 2, 0,
				selected ? ColorScheme.BRAND_ORANGE : ColorScheme.DARKER_GRAY_COLOR),
			BorderFactory.createEmptyBorder(5, 0, 4, 0)));
		Ui.onClick(label, () -> openTab(tab));
		return label;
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

	private void openSkill(Skill skill, int level)
	{
		taskList().showSkill(skill, level);
		openTab(PanelState.Tab.TASKS);
	}

	private void toggle(String section)
	{
		state.toggle(section);
		redraw();
	}
}
