package com.camjewell.diaryhelper.ui;

import com.camjewell.diaryhelper.data.DiaryRegion;
import com.camjewell.diaryhelper.data.Tier;
import com.camjewell.diaryhelper.logic.DiaryView;
import com.camjewell.diaryhelper.logic.TaskQuery;
import com.camjewell.diaryhelper.logic.TaskSort;
import com.camjewell.diaryhelper.logic.TaskStatus;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import lombok.Value;
import net.runelite.api.Skill;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.components.FlatTextField;
import net.runelite.client.ui.components.IconTextField;

/**
 * Search, filters and sort over every task. The controls stay in place while the results are redrawn, so typing
 * isn't interrupted.
 */
final class TaskListView
{
	private static final String FILTERS_SECTION = "TASKS:FILTERS";
	private static final List<TaskStatus> STATUSES = List.of(TaskStatus.CAN_DO, TaskStatus.CAN_BOOST,
		TaskStatus.MISSING, TaskStatus.NEEDS_CHECKING, TaskStatus.COMPLETED);
	private static final int PAGE = 40;
	private static final int SEARCH_DELAY_MS = 200;
	private static final int LABEL_WIDTH = 54;
	private static final int ROW_HEIGHT = 28;

	private final PanelState state;
	private final TaskQuery query;
	private final Runnable redraw;

	private final JPanel root = Ui.column();
	private final JPanel filters = Ui.column();
	private final JPanel statuses = Ui.grid(3);
	private final JPanel filterButtons = Ui.grid(2);
	private final JPanel results = Ui.column();
	private final IconTextField search = new IconTextField();
	private final Timer searchTimer;
	/** Copies the query into each control. */
	private final List<Runnable> controls = new ArrayList<>();
	private int limit = PAGE;
	/** True while the controls are being filled in, so that doesn't count as the user changing them. */
	private boolean filling;

	/** An entry in a drop-down; a null value means "any". */
	@Value
	private static class Option<T>
	{
		T value;
		String text;

		@Override
		public String toString()
		{
			return text;
		}
	}

	TaskListView(PanelState state, List<DiaryView.RegionView> regions, Runnable redraw)
	{
		this.state = state;
		this.query = state.getQuery();
		this.redraw = redraw;

		searchTimer = new Timer(SEARCH_DELAY_MS, e ->
		{
			query.setSearch(search.getText());
			changed();
		});
		searchTimer.setRepeats(false);
		buildSearch();
		root.add(Box.createVerticalStrut(Ui.GAP));
		root.add(statuses);
		root.add(Box.createVerticalStrut(Ui.GAP));
		combo(root, "Sort", options(Stream.of(TaskSort.values()), TaskSort::getDisplayName, null),
			query::getSort, query::setSort);
		root.add(Box.createVerticalStrut(4));
		root.add(filterButtons);
		root.add(filters);
		buildFilters(regions);
		root.add(Box.createVerticalStrut(Ui.GAP));
		root.add(results);
		fill();
	}

	JPanel getComponent()
	{
		return root;
	}

	/** Stops the pending search, if any. */
	void close()
	{
		searchTimer.stop();
	}

	/** Shows the skill's open tasks, the lowest level first. */
	void showSkill(Skill skill)
	{
		reset();
		query.setSkill(skill);
		query.setSort(TaskSort.HIGHEST_LEVEL);
		fill();
		save();
	}

	/** Shows every task with this status. */
	void showStatus(TaskStatus status)
	{
		reset();
		query.setStatus(status);
		fill();
		save();
	}

	private void reset()
	{
		searchTimer.stop();
		query.setSearch("");
		query.setRegion("");
		query.setTier(null);
		query.setStatus(null);
		query.setSkill(null);
		query.setHideCompleted(true);
	}

	private void save()
	{
		limit = PAGE;
		state.saveQuery();
	}

	private void pickStatus(TaskStatus status)
	{
		query.setStatus(status);
		changed();
	}

	private void changed()
	{
		save();
		redraw.run();
	}

	private void fill()
	{
		filling = true;
		controls.forEach(Runnable::run);
		filling = false;
	}

	private void buildSearch()
	{
		search.setIcon(IconTextField.Icon.SEARCH);
		search.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		search.setHoverBackgroundColor(ColorScheme.DARK_GRAY_HOVER_COLOR);
		search.setToolTipText("Task, region, skill, quest or item");
		for (Component part : search.getComponents())
		{
			if (part instanceof FlatTextField)
			{
				Ui.smooth(((FlatTextField) part).getTextField()).setFont(Ui.BODY);
			}
		}
		size(search, Ui.CONTENT_WIDTH, 32);
		search.addClearListener(searchTimer::restart);
		search.getDocument().addDocumentListener(new DocumentListener()
		{
			@Override
			public void insertUpdate(DocumentEvent e)
			{
				typed();
			}

			@Override
			public void removeUpdate(DocumentEvent e)
			{
				typed();
			}

			@Override
			public void changedUpdate(DocumentEvent e)
			{
				typed();
			}
		});
		controls.add(() -> search.setText(query.getSearch()));
		root.add(search);
	}

	private void typed()
	{
		if (!filling)
		{
			searchTimer.restart();
		}
	}

	private void buildFilters(List<DiaryView.RegionView> regions)
	{
		filters.add(Box.createVerticalStrut(Ui.GAP));
		List<DiaryRegion> diaries = regions.stream().map(DiaryView.RegionView::getRegion).collect(Collectors.toList());
		List<Option<String>> regionOptions = options(diaries.stream().map(DiaryRegion::getId),
			id -> diaries.stream().filter(region -> region.getId().equals(id)).findFirst().get().getName(), null);
		regionOptions.add(0, new Option<>("", "Any"));
		combo(filters, "Region", regionOptions, query::getRegion, query::setRegion);
		combo(filters, "Tier", options(Stream.of(Tier.values()), Tier::getDisplayName, "Any"),
			query::getTier, query::setTier);
		combo(filters, "Skill", options(Stream.of(Skill.values())
			.sorted(Comparator.comparing(Skill::getName)), Skill::getName, "Any"), query::getSkill, query::setSkill);

		JCheckBox hide = Ui.smooth(new JCheckBox("Hide completed"));
		hide.setFont(Ui.BODY);
		hide.setForeground(Ui.TEXT);
		hide.setOpaque(false);
		hide.setFocusable(false);
		hide.setAlignmentX(Component.LEFT_ALIGNMENT);
		hide.addActionListener(e ->
		{
			query.setHideCompleted(hide.isSelected());
			changed();
		});
		controls.add(() -> hide.setSelected(query.isHideCompleted()));
		filters.add(hide);
	}

	private static <T> List<Option<T>> options(Stream<T> values, Function<T, String> name, String any)
	{
		List<Option<T>> options = new ArrayList<>();
		if (any != null)
		{
			options.add(new Option<>(null, any));
		}
		values.forEach(value -> options.add(new Option<>(value, name.apply(value))));
		return options;
	}

	private <T> void combo(JPanel parent, String title, List<Option<T>> options, Supplier<T> get,
		Consumer<T> set)
	{
		JComboBox<Option<T>> box = Ui.smooth(new JComboBox<>());
		options.forEach(box::addItem);
		box.setFont(Ui.BODY);
		box.setFocusable(false);
		box.setMaximumRowCount(12);
		box.addActionListener(e ->
		{
			if (!filling && box.getSelectedIndex() >= 0)
			{
				set.accept(options.get(box.getSelectedIndex()).getValue());
				changed();
			}
		});
		controls.add(() ->
		{
			int index = 0;
			for (int i = 0; i < options.size(); i++)
			{
				if (Objects.equals(options.get(i).getValue(), get.get()))
				{
					index = i;
				}
			}
			box.setSelectedIndex(index);
		});
		parent.add(labelled(title, size(box, Ui.CONTENT_WIDTH - LABEL_WIDTH, ROW_HEIGHT)));
		parent.add(Box.createVerticalStrut(4));
	}

	private static JPanel labelled(String title, JComponent field)
	{
		JPanel row = new JPanel(new BorderLayout());
		row.setOpaque(false);
		row.setAlignmentX(Component.LEFT_ALIGNMENT);
		row.add(size(Ui.label(title, Ui.MUTED, Ui.BODY), LABEL_WIDTH, ROW_HEIGHT), BorderLayout.WEST);
		row.add(field, BorderLayout.CENTER);
		return size(row, Ui.CONTENT_WIDTH, ROW_HEIGHT);
	}

	/** Ignores what the component asks for, so a long entry can't make the panel wider. It still fills the panel. */
	private static <T extends JComponent> T size(T component, int width, int height)
	{
		Dimension size = new Dimension(width, height);
		component.setMinimumSize(size);
		component.setPreferredSize(size);
		component.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
		component.setAlignmentX(Component.LEFT_ALIGNMENT);
		return component;
	}

	void update(DiaryView view, Consumer<String> toggle)
	{
		boolean open = state.isExpanded(FILTERS_SECTION);
		// The status has its own buttons
		int active = query.activeFilters() - (query.getStatus() == null ? 0 : 1);
		statuses.removeAll();
		statuses.add(new FlatButton("All", null, query.getStatus() == null, () -> pickStatus(null)));
		for (TaskStatus status : STATUSES)
		{
			FlatButton button = new FlatButton(Ui.shortName(status), Glyph.dot(Ui.color(status)),
				query.getStatus() == status, () -> pickStatus(status));
			button.setBorder(BorderFactory.createEmptyBorder());
			button.setFont(Ui.SMALL.deriveFont(12f));
			button.setToolTipText(status.getDisplayName());
			statuses.add(button);
		}
		filterButtons.removeAll();
		filterButtons.add(new FlatButton("Filters" + (active == 0 ? "" : " (" + active + ")"), Glyph.chevron(open),
			false, () -> toggle.accept(FILTERS_SECTION)));
		filterButtons.add(new FlatButton("Clear all", null, false, () ->
		{
			reset();
			fill();
			changed();
		}));
		filters.setVisible(open);

		results.removeAll();
		List<TaskQuery.Match> matches = query.run(view);
		results.add(Ui.small(matches.size() + (matches.size() == 1 ? " task" : " tasks"), Ui.MUTED, Ui.CONTENT_WIDTH));
		for (TaskQuery.Match match : matches.subList(0, Math.min(limit, matches.size())))
		{
			results.add(Box.createVerticalStrut(6));
			String source = match.getRegion().getName() + ", " + match.getTask().getTask().getTier().getDisplayName();
			boolean synced = view.getRegions().stream()
				.anyMatch(region -> region.getRegion() == match.getRegion() && region.isSynced());
			results.add(TaskRow.build(match.getTask(), source, view.getAccount(), synced, state, toggle));
		}
		if (matches.size() > limit)
		{
			results.add(Box.createVerticalStrut(Ui.GAP));
			results.add(new FlatButton("Show more (" + (matches.size() - limit) + " left)", null, false, () ->
			{
				limit += PAGE;
				redraw.run();
			}));
		}
	}
}
