package com.camjewell.diaryhelper.ui;

import com.camjewell.diaryhelper.data.DiaryTask;
import com.camjewell.diaryhelper.data.Tier;
import com.camjewell.diaryhelper.logic.AccountSnapshot;
import com.camjewell.diaryhelper.logic.DiaryView;
import com.camjewell.diaryhelper.logic.Requirement;
import com.camjewell.diaryhelper.logic.TaskStatus;
import com.camjewell.diaryhelper.logic.TierSummary;
import java.awt.FlowLayout;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import javax.swing.Box;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import net.runelite.client.util.LinkBrowser;

/**
 * One region: collapsible tiers with their tasks.
 */
final class RegionDetailView
{
	private static final DateTimeFormatter SYNC_TIME =
		DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT);
	private static final int TASK_GAP = 4;

	private RegionDetailView()
	{
	}

	static void build(JPanel content, DiaryView view, DiaryView.RegionView region, PanelState state,
		Runnable back, Consumer<String> toggle)
	{
		List<DiaryView.TaskView> tasks = region.getTasks();
		JPanel buttons = Ui.grid(2);
		buttons.add(new FlatButton("All diaries", Glyph.back(), false, back));
		buttons.add(new FlatButton("Open wiki", null, false, () -> LinkBrowser.browse(region.getRegion().getWiki())));
		content.add(buttons);
		content.add(Box.createVerticalStrut(Ui.GAP));

		Card card = Ui.card();
		card.add(Ui.text(region.getRegion().getName(), Ui.TEXT, Ui.TITLE, Ui.CARD_WIDTH));
		if (region.isSynced())
		{
			card.add(Box.createVerticalStrut(4));
			card.add(Ui.row(Ui.label(DiaryView.count(tasks, TaskStatus.COMPLETED) + " of " + tasks.size() + " done",
				Ui.TEXT, Ui.BODY), OverviewView.ready(tasks)));
			card.add(Box.createVerticalStrut(8));
			card.add(OverviewView.statusBar(tasks, 8));
		}
		card.add(Box.createVerticalStrut(6));
		card.add(Ui.small(syncText(region, view), Ui.MUTED, Ui.CARD_WIDTH));
		content.add(card);

		for (Tier tier : Tier.values())
		{
			content.add(Box.createVerticalStrut(Ui.GAP));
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

		Card header = Ui.card();
		JLabel name = Ui.label(tier.getDisplayName(), Ui.TEXT, Ui.HEADING);
		name.setIcon(Glyph.chevron(expanded));
		name.setIconTextGap(7);
		JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
		right.setOpaque(false);
		JComponent ready = OverviewView.ready(tasks);
		if (ready != null)
		{
			right.add(ready);
			right.add(Box.createHorizontalStrut(8));
		}
		right.add(Ui.label((region.isSynced() ? done : "?") + "/" + tasks.size(), Ui.TEXT, Ui.BODY));
		header.add(Ui.row(name, right));
		header.add(Box.createVerticalStrut(8));
		header.add(new ProgressBar(tasks.size(), 4).part(done,
			done == tasks.size() ? Ui.color(TaskStatus.CAN_DO) : Ui.ACCENT));
		Ui.onClick(header, () -> toggle.accept(section));
		content.add(header);

		if (expanded)
		{
			summary(content, account, region, tasks, section, state, toggle);
			for (DiaryView.TaskView task : tasks)
			{
				content.add(Box.createVerticalStrut(TASK_GAP));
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
		Card panel = Ui.card();
		JPanel title = Ui.row(Ui.label("Needed for this tier", Ui.TEXT, Ui.BODY), Ui.icon(Glyph.chevron(expanded)));
		Ui.onClick(title, panel, () -> toggle.accept(section));
		panel.add(title);
		if (expanded)
		{
			panel.add(Box.createVerticalStrut(6));
			combined.forEach(requirement -> panel.add(TaskDetails.requirement(requirement, account, Ui.CARD_WIDTH)));
		}
		content.add(Box.createVerticalStrut(TASK_GAP));
		content.add(panel);
	}
}
