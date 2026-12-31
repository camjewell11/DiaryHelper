package com.camjewell.diaryhelper.ui;

import com.camjewell.diaryhelper.data.Tier;
import com.camjewell.diaryhelper.logic.DiaryView;
import com.camjewell.diaryhelper.logic.TaskStatus;
import java.awt.Color;
import java.awt.Component;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JComponent;
import javax.swing.JPanel;

/**
 * The total, and every region with its progress per tier.
 */
final class OverviewView
{
	private OverviewView()
	{
	}

	static void build(JPanel content, DiaryView view, Consumer<String> openRegion, Consumer<TaskStatus> openStatus)
	{
		List<DiaryView.TaskView> all = new ArrayList<>();
		view.getRegions().forEach(region -> all.addAll(region.getTasks()));

		content.add(total(all, view, openStatus));
		for (DiaryView.RegionView region : view.getRegions())
		{
			content.add(Box.createVerticalStrut(Ui.GAP));
			content.add(region(region, openRegion));
		}
	}

	private static JPanel total(List<DiaryView.TaskView> tasks, DiaryView view, Consumer<TaskStatus> openStatus)
	{
		Card card = Ui.card();
		if (view.getAccount() == null)
		{
			card.add(Ui.text("Log in to see what you can do", Ui.TEXT, Ui.HEADING, Ui.CARD_WIDTH));
			return card;
		}
		long done = DiaryView.count(tasks, TaskStatus.COMPLETED);
		card.add(Ui.label(done + " of " + tasks.size() + " done", Ui.TEXT, Ui.TITLE));
		card.add(Box.createVerticalStrut(8));
		card.add(statusBar(tasks, 8));
		card.add(Box.createVerticalStrut(10));

		JPanel buttons = Ui.grid(3);
		for (TaskStatus status : List.of(TaskStatus.CAN_DO, TaskStatus.CAN_BOOST, TaskStatus.NEEDS_CHECKING))
		{
			Card button = new Card(Ui.CONTROL, Ui.CONTROL_HOVER);
			button.setLayout(new GridLayout(2, 1));
			button.setBorder(BorderFactory.createEmptyBorder(5, 2, 6, 2));
			button.add(Ui.centered(String.valueOf(DiaryView.count(tasks, status)), Ui.color(status), Ui.TITLE));
			button.add(Ui.centered(Ui.shortName(status), Ui.TEXT, Ui.SMALL));
			for (Component part : button.getComponents())
			{
				((JComponent) part).setToolTipText(status.getDisplayName());
			}
			Ui.onClick(button, () -> openStatus.accept(status));
			buttons.add(button);
		}
		card.add(buttons);
		return card;
	}

	/** What is done, then what could be done. */
	static JComponent statusBar(List<DiaryView.TaskView> tasks, int height)
	{
		ProgressBar bar = new ProgressBar(tasks.size(), height);
		for (TaskStatus status : List.of(TaskStatus.COMPLETED, TaskStatus.CAN_DO, TaskStatus.CAN_BOOST))
		{
			bar.part(DiaryView.count(tasks, status), Ui.color(status));
		}
		return bar;
	}

	/** How many tasks can be done now, or null when there is nothing to say. */
	static JComponent ready(List<DiaryView.TaskView> tasks)
	{
		long now = DiaryView.count(tasks, TaskStatus.CAN_DO);
		return now == 0 ? null : Ui.pill(now + " now", Ui.color(TaskStatus.CAN_DO));
	}

	private static JPanel region(DiaryView.RegionView region, Consumer<String> openRegion)
	{
		Card card = Ui.card();
		card.add(Ui.row(Ui.label(region.getRegion().getName(), Ui.TEXT, Ui.BODY_BOLD),
			region.isSynced() ? ready(region.getTasks()) : Ui.label("Not synced", Ui.MUTED, Ui.SMALL)));
		card.add(Box.createVerticalStrut(8));

		JPanel tiers = Ui.grid(Tier.values().length);
		for (Tier tier : Tier.values())
		{
			tiers.add(tier(region, tier));
		}
		card.add(tiers);
		Ui.onClick(card, () -> openRegion.accept(region.getRegion().getId()));
		return card;
	}

	private static JPanel tier(DiaryView.RegionView region, Tier tier)
	{
		List<DiaryView.TaskView> tasks = region.tier(tier);
		long done = DiaryView.count(tasks, TaskStatus.COMPLETED);
		boolean complete = region.isSynced() && done == tasks.size();
		Color color = complete ? Ui.color(TaskStatus.CAN_DO) : Ui.TEXT;

		JPanel cell = Ui.column();
		cell.add(Ui.label(tier.getDisplayName(), Ui.MUTED, Ui.SMALL));
		cell.add(Box.createVerticalStrut(1));
		cell.add(Ui.label((region.isSynced() ? done : "?") + "/" + tasks.size(), color, Ui.BODY));
		cell.add(Box.createVerticalStrut(4));
		cell.add(new ProgressBar(tasks.size(), 4).part(done, complete ? color : Ui.ACCENT));
		return cell;
	}
}
