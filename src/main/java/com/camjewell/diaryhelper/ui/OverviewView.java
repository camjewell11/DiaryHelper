package com.camjewell.diaryhelper.ui;

import com.camjewell.diaryhelper.data.Tier;
import com.camjewell.diaryhelper.logic.DiaryView;
import com.camjewell.diaryhelper.logic.TaskStatus;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

/**
 * The total, and every region with its progress per tier.
 */
final class OverviewView
{
	private OverviewView()
	{
	}

	static void build(JPanel content, DiaryView view, Consumer<String> openRegion)
	{
		List<DiaryView.TaskView> all = new ArrayList<>();
		view.getRegions().forEach(region -> all.addAll(region.getTasks()));

		content.add(total(all, view));
		for (DiaryView.RegionView region : view.getRegions())
		{
			content.add(Box.createVerticalStrut(6));
			content.add(region(region, openRegion));
		}
	}

	private static JPanel total(List<DiaryView.TaskView> tasks, DiaryView view)
	{
		JPanel panel = Ui.column(ColorScheme.DARKER_GRAY_COLOR);
		panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
		int width = Ui.CONTENT_WIDTH - 16;
		if (view.getAccount() == null)
		{
			panel.add(Ui.text("Log in to see what you can do", Color.WHITE, FontManager.getRunescapeBoldFont(), width));
			return panel;
		}
		long now = DiaryView.count(tasks, TaskStatus.CAN_DO);
		long boost = DiaryView.count(tasks, TaskStatus.CAN_BOOST);
		long check = DiaryView.count(tasks, TaskStatus.NEEDS_CHECKING);
		panel.add(Ui.text(now + (now == 1 ? " task" : " tasks") + " you can do now", Ui.color(TaskStatus.CAN_DO),
			FontManager.getRunescapeBoldFont(), width));
		if (boost > 0)
		{
			panel.add(Ui.small(boost + " more with a boost", Ui.color(TaskStatus.CAN_BOOST), width));
		}
		if (check > 0)
		{
			panel.add(Ui.small(check + (check == 1 ? " needs" : " need") + " checking",
				Ui.color(TaskStatus.NEEDS_CHECKING), width));
		}
		return panel;
	}

	private static JPanel region(DiaryView.RegionView region, Consumer<String> openRegion)
	{
		JPanel card = Ui.column(ColorScheme.DARKER_GRAY_COLOR);
		card.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));

		JPanel header = new JPanel(new BorderLayout());
		header.setOpaque(false);
		header.setAlignmentX(Component.LEFT_ALIGNMENT);
		JLabel name = new JLabel(region.getRegion().getName());
		name.setFont(FontManager.getRunescapeBoldFont());
		name.setForeground(Color.WHITE);
		header.add(name, BorderLayout.WEST);

		long now = DiaryView.count(region.getTasks(), TaskStatus.CAN_DO);
		JLabel state = new JLabel(region.isSynced() ? now + " now" : "Not synced", SwingConstants.RIGHT);
		state.setFont(FontManager.getRunescapeSmallFont());
		state.setForeground(region.isSynced() && now > 0 ? Ui.color(TaskStatus.CAN_DO) : Ui.MUTED);
		header.add(state, BorderLayout.EAST);
		card.add(header);
		card.add(Box.createVerticalStrut(4));

		JPanel tiers = new JPanel(new GridLayout(1, Tier.values().length, 4, 0));
		tiers.setOpaque(false);
		tiers.setAlignmentX(Component.LEFT_ALIGNMENT);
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

		JPanel cell = new JPanel(new GridLayout(2, 1));
		cell.setBackground(ColorScheme.DARK_GRAY_COLOR);
		cell.setBorder(BorderFactory.createEmptyBorder(3, 2, 3, 2));
		JLabel name = new JLabel(tier.getDisplayName(), SwingConstants.CENTER);
		name.setFont(FontManager.getRunescapeSmallFont());
		name.setForeground(Ui.MUTED);
		JLabel count = new JLabel((region.isSynced() ? done : "?") + "/" + tasks.size(), SwingConstants.CENTER);
		count.setFont(FontManager.getRunescapeSmallFont());
		count.setForeground(complete ? Ui.color(TaskStatus.CAN_DO) : Color.WHITE);
		cell.add(name);
		cell.add(count);
		return cell;
	}
}
