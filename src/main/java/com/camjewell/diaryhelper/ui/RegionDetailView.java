package com.camjewell.diaryhelper.ui;

import com.camjewell.diaryhelper.data.DiaryTask;
import com.camjewell.diaryhelper.data.Tier;
import com.camjewell.diaryhelper.logic.AccountSnapshot;
import com.camjewell.diaryhelper.logic.DiaryView;
import com.camjewell.diaryhelper.logic.Requirement;
import com.camjewell.diaryhelper.logic.TaskStatus;
import com.camjewell.diaryhelper.logic.TierSummary;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

/**
 * One region: collapsible tiers with their tasks.
 */
final class RegionDetailView
{
	private static final DateTimeFormatter SYNC_TIME =
		DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT);

	private RegionDetailView()
	{
	}

	static void build(JPanel content, DiaryView view, DiaryView.RegionView region, PanelState state,
		Runnable back, Consumer<String> toggle)
	{
		JTextArea backLink = Ui.small("< All diaries", ColorScheme.BRAND_ORANGE, Ui.CONTENT_WIDTH);
		Ui.onClick(backLink, back);
		content.add(backLink);
		content.add(Box.createVerticalStrut(4));
		content.add(Ui.text(region.getRegion().getName() + " Diary", Color.WHITE, FontManager.getRunescapeBoldFont(),
			Ui.CONTENT_WIDTH));
		content.add(Ui.small(syncText(region, view), Ui.MUTED, Ui.CONTENT_WIDTH));

		for (Tier tier : Tier.values())
		{
			content.add(Box.createVerticalStrut(6));
			tier(content, view.getAccount(), region, tier, state, toggle);
		}
	}

	private static String syncText(DiaryView.RegionView region, DiaryView view)
	{
		if (region.getSyncedAt() == null)
		{
			return "Not synced. Log in to sync this diary.";
		}
		String time = SYNC_TIME.format(Instant.ofEpochMilli(region.getSyncedAt()).atZone(ZoneId.systemDefault()));
		return "Last synced " + time + (view.isLoggedIn() ? "" : " (logged out)");
	}

	private static void tier(JPanel content, AccountSnapshot account, DiaryView.RegionView region, Tier tier,
		PanelState state, Consumer<String> toggle)
	{
		List<DiaryView.TaskView> tasks = region.tier(tier);
		String section = region.getRegion().getId() + ":" + tier.name();
		boolean expanded = state.isExpanded(section);
		long done = DiaryView.count(tasks, TaskStatus.COMPLETED);
		long now = DiaryView.count(tasks, TaskStatus.CAN_DO);

		JPanel header = new JPanel(new BorderLayout())
		{
			@Override
			public Dimension getMaximumSize()
			{
				return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
			}
		};
		header.setAlignmentX(Component.LEFT_ALIGNMENT);
		header.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		header.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
		JLabel name = new JLabel((expanded ? "- " : "+ ") + tier.getDisplayName() + "  "
			+ (region.isSynced() ? done : "?") + "/" + tasks.size());
		name.setFont(FontManager.getRunescapeBoldFont());
		name.setForeground(Color.WHITE);
		header.add(name, BorderLayout.WEST);
		if (now > 0)
		{
			JLabel ready = new JLabel(now + " now");
			ready.setFont(FontManager.getRunescapeSmallFont());
			ready.setForeground(Ui.color(TaskStatus.CAN_DO));
			header.add(ready, BorderLayout.EAST);
		}
		Ui.onClick(header, () -> toggle.accept(section));
		content.add(header);

		if (expanded)
		{
			summary(content, account, region, tasks, section, state, toggle);
			for (DiaryView.TaskView task : tasks)
			{
				content.add(Box.createVerticalStrut(2));
				content.add(TaskRow.build(task, "", account, region.isSynced(), state, toggle));
			}
		}
	}

	private static void summary(JPanel content, AccountSnapshot account, DiaryView.RegionView region,
		List<DiaryView.TaskView> tasks, String tierSection, PanelState state, Consumer<String> toggle)
	{
		List<DiaryTask> open = tasks.stream()
			.filter(task -> task.getStatus() != TaskStatus.COMPLETED)
			.map(DiaryView.TaskView::getTask)
			.collect(Collectors.toList());
		List<Requirement> combined = TierSummary.combine(open);
		if (combined.isEmpty())
		{
			return;
		}

		String section = tierSection + ":SUMMARY";
		boolean expanded = state.isExpanded(section);
		JPanel panel = Ui.column(ColorScheme.DARKER_GRAY_COLOR);
		panel.setBorder(BorderFactory.createEmptyBorder(4, TaskRow.STATUS_BAR + TaskRow.PADDING, 4, TaskRow.PADDING));
		JTextArea title = Ui.small((expanded ? "- " : "+ ") + "Requirements to finish this tier", Ui.MUTED, TaskRow.TEXT_WIDTH);
		Ui.onClick(title, () -> toggle.accept(section));
		panel.add(title);
		if (expanded)
		{
			combined.forEach(requirement -> panel.add(TaskDetails.requirement(requirement, account, TaskRow.TEXT_WIDTH)));
		}
		content.add(Box.createVerticalStrut(2));
		content.add(panel);
	}
}
