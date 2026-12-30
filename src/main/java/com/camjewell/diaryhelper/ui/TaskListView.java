package com.camjewell.diaryhelper.ui;

import com.camjewell.diaryhelper.data.DiaryRegion;
import com.camjewell.diaryhelper.data.Tier;
import com.camjewell.diaryhelper.logic.DiaryView;
import com.camjewell.diaryhelper.logic.Requirements;
import com.camjewell.diaryhelper.logic.TaskFacts;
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
import javax.swing.Box;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import lombok.Value;
import net.runelite.api.Quest;
import net.runelite.api.Skill;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.components.IconTextField;

/**
 * Search, filters and sort over every task. The controls stay in place while the results are redrawn, so typing
 * isn't interrupted.
 */
final class TaskListView
{
	private static final String FILTERS_SECTION = "TASKS:FILTERS";
	private static final int PAGE = 40;
	private static final int SEARCH_DELAY_MS = 200;
	private static final int LABEL_WIDTH = 52;
	private static final int ROW_HEIGHT = 24;

	private final PanelState state;
	private final TaskQuery query;
	private final Runnable redraw;

	private final JPanel root = Ui.column(ColorScheme.DARK_GRAY_COLOR);
	private final JPanel filters = Ui.column(ColorScheme.DARK_GRAY_COLOR);
	private final JPanel filterTitle = Ui.column(ColorScheme.DARK_GRAY_COLOR);
	private final JPanel results = Ui.column(ColorScheme.DARK_GRAY_COLOR);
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
		root.add(Box.createVerticalStrut(4));
		combo(root, "Sort", options(Stream.of(TaskSort.values()), TaskSort::getDisplayName, null),
			query::getSort, query::setSort);
		root.add(filterTitle);
		root.add(filters);
		buildFilters(regions);
		root.add(Box.createVerticalStrut(4));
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

	void showSkill(Skill skill, int level)
	{
		reset();
		query.setSkill(skill);
		query.setMinLevel(level);
		query.setMaxLevel(level);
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
		query.setMinLevel(0);
		query.setMaxLevel(TaskQuery.MAX_LEVEL);
		query.setQuest(null);
		query.setHideCompleted(true);
	}

	private void save()
	{
		limit = PAGE;
		state.saveQuery();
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
		size(search, Ui.CONTENT_WIDTH, 28);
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
		List<DiaryRegion> diaries = regions.stream().map(DiaryView.RegionView::getRegion).collect(Collectors.toList());
		List<Option<String>> regionOptions = options(diaries.stream().map(DiaryRegion::getId),
			id -> diaries.stream().filter(region -> region.getId().equals(id)).findFirst().get().getName(), null);
		regionOptions.add(0, new Option<>("", "Any"));
		combo(filters, "Region", regionOptions, query::getRegion, query::setRegion);
		combo(filters, "Tier", options(Stream.of(Tier.values()), Tier::getDisplayName, "Any"),
			query::getTier, query::setTier);
		combo(filters, "Status", options(Stream.of(TaskStatus.values()), TaskStatus::getDisplayName, "Any"),
			query::getStatus, query::setStatus);
		combo(filters, "Skill", options(Stream.of(Skill.values())
			.sorted(Comparator.comparing(Skill::getName)), Skill::getName, "Any"), query::getSkill, query::setSkill);
		filters.add(levels());
		filters.add(Box.createVerticalStrut(2));
		combo(filters, "Quest", options(regions.stream()
			.flatMap(region -> region.getTasks().stream())
			.flatMap(task -> TaskFacts.find(task.getTask(), Requirements.QuestProgress.class).stream())
			.map(Requirements.QuestProgress::getQuest)
			.distinct()
			.sorted(Comparator.comparing(Quest::getName)), Quest::getName, "Any"), query::getQuest, query::setQuest);

		JCheckBox hide = new JCheckBox("Hide completed");
		hide.setFont(FontManager.getRunescapeSmallFont());
		hide.setBackground(ColorScheme.DARK_GRAY_COLOR);
		hide.setAlignmentX(Component.LEFT_ALIGNMENT);
		hide.addActionListener(e ->
		{
			query.setHideCompleted(hide.isSelected());
			changed();
		});
		controls.add(() -> hide.setSelected(query.isHideCompleted()));
		filters.add(hide);

		JTextArea clear = Ui.small("Clear search and filters", ColorScheme.BRAND_ORANGE, Ui.CONTENT_WIDTH);
		Ui.onClick(clear, () ->
		{
			reset();
			fill();
			changed();
		});
		filters.add(clear);
	}

	private JPanel levels()
	{
		SpinnerNumberModel min = new SpinnerNumberModel(0, 0, TaskQuery.MAX_LEVEL, 1);
		SpinnerNumberModel max = new SpinnerNumberModel(TaskQuery.MAX_LEVEL, 0, TaskQuery.MAX_LEVEL, 1);
		min.addChangeListener(e -> levelsChanged(min, max, true));
		max.addChangeListener(e -> levelsChanged(min, max, false));
		controls.add(() ->
		{
			min.setValue(query.getMinLevel());
			max.setValue(query.getMaxLevel());
		});

		JPanel fields = new JPanel(new BorderLayout(4, 0));
		fields.setOpaque(false);
		int width = (Ui.CONTENT_WIDTH - LABEL_WIDTH - 24) / 2;
		fields.add(size(new JSpinner(min), width, ROW_HEIGHT), BorderLayout.WEST);
		fields.add(label("to"), BorderLayout.CENTER);
		fields.add(size(new JSpinner(max), width, ROW_HEIGHT), BorderLayout.EAST);
		return labelled("Level", fields);
	}

	private void levelsChanged(SpinnerNumberModel min, SpinnerNumberModel max, boolean minMoved)
	{
		if (filling)
		{
			return;
		}
		int low = min.getNumber().intValue();
		int high = max.getNumber().intValue();
		if (low > high)
		{
			// Push the other end along instead of showing an empty range; that fires this again
			(minMoved ? max : min).setValue(minMoved ? low : high);
			return;
		}
		query.setMinLevel(low);
		query.setMaxLevel(high);
		changed();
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
		JComboBox<Option<T>> box = new JComboBox<>();
		options.forEach(box::addItem);
		box.setFont(FontManager.getRunescapeSmallFont());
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
		parent.add(Box.createVerticalStrut(2));
	}

	private static JPanel labelled(String title, JComponent field)
	{
		JPanel row = new JPanel(new BorderLayout());
		row.setOpaque(false);
		row.setAlignmentX(Component.LEFT_ALIGNMENT);
		row.add(size(label(title), LABEL_WIDTH, ROW_HEIGHT), BorderLayout.WEST);
		row.add(field, BorderLayout.CENTER);
		return size(row, Ui.CONTENT_WIDTH, ROW_HEIGHT);
	}

	private static JLabel label(String text)
	{
		JLabel label = new JLabel(text);
		label.setFont(FontManager.getRunescapeSmallFont());
		label.setForeground(Ui.MUTED);
		return label;
	}

	/** Fixes the size, so a long entry can't make the panel wider. */
	private static <T extends JComponent> T size(T component, int width, int height)
	{
		Dimension size = new Dimension(width, height);
		component.setMinimumSize(size);
		component.setPreferredSize(size);
		component.setMaximumSize(size);
		component.setAlignmentX(Component.LEFT_ALIGNMENT);
		return component;
	}

	void update(DiaryView view, Consumer<String> toggle)
	{
		boolean open = state.isExpanded(FILTERS_SECTION);
		int active = query.activeFilters();
		filterTitle.removeAll();
		JTextArea title = Ui.small((open ? "- " : "+ ") + "Filters" + (active == 0 ? "" : " (" + active + " on)"),
			ColorScheme.BRAND_ORANGE, Ui.CONTENT_WIDTH);
		Ui.onClick(title, () -> toggle.accept(FILTERS_SECTION));
		filterTitle.add(title);
		filters.setVisible(open);

		results.removeAll();
		List<TaskQuery.Match> matches = query.run(view);
		results.add(Ui.small(matches.size() + (matches.size() == 1 ? " task" : " tasks"), Ui.MUTED, Ui.CONTENT_WIDTH));
		for (TaskQuery.Match match : matches.subList(0, Math.min(limit, matches.size())))
		{
			results.add(Box.createVerticalStrut(2));
			String source = match.getRegion().getName() + " - " + match.getTask().getTask().getTier().getDisplayName();
			boolean synced = view.getRegions().stream()
				.anyMatch(region -> region.getRegion() == match.getRegion() && region.isSynced());
			results.add(TaskRow.build(match.getTask(), source, view.getAccount(), synced, state, toggle));
		}
		if (matches.size() > limit)
		{
			JTextArea more = Ui.small("Show more (" + (matches.size() - limit) + " left)", ColorScheme.BRAND_ORANGE,
				Ui.CONTENT_WIDTH);
			Ui.onClick(more, () ->
			{
				limit += PAGE;
				redraw.run();
			});
			results.add(Box.createVerticalStrut(4));
			results.add(more);
		}
	}
}
