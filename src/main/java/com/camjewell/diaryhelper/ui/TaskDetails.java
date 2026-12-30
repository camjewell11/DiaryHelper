package com.camjewell.diaryhelper.ui;

import com.camjewell.diaryhelper.data.DiaryTask;
import com.camjewell.diaryhelper.data.ItemNeed;
import com.camjewell.diaryhelper.logic.AccountSnapshot;
import com.camjewell.diaryhelper.logic.BoostPool;
import com.camjewell.diaryhelper.logic.ItemCount;
import com.camjewell.diaryhelper.logic.Outcome;
import com.camjewell.diaryhelper.logic.Requirement;
import java.awt.Color;
import java.util.List;
import java.util.Locale;
import javax.swing.Box;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.util.LinkBrowser;

/**
 * The part of a task that shows once it is expanded.
 */
final class TaskDetails
{
	private TaskDetails()
	{
	}

	static void build(JPanel parent, DiaryTask task, AccountSnapshot account, int width)
	{
		if (!task.getRequirements().isEmpty())
		{
			heading(parent, "Requirements", width);
			for (Requirement requirement : task.getRequirements())
			{
				parent.add(requirement(requirement, account, width));
			}
		}
		if (!task.getItems().isEmpty())
		{
			heading(parent, "Items", width);
			for (ItemNeed need : task.getItems())
			{
				item(parent, need, account, width);
			}
		}
		heading(parent, "Steps", width);
		int number = 1;
		for (String step : task.getSteps())
		{
			parent.add(Ui.small(number++ + ". " + step, Color.WHITE, width));
		}
		list(parent, "Notes", task.getNotes(), width);
		heading(parent, "Where", width);
		parent.add(Ui.small(task.getLocation(), Color.WHITE, width));
		list(parent, "Not confirmed", task.getUnverified(), width);

		parent.add(Box.createVerticalStrut(4));
		JTextArea link = Ui.small("Open wiki page", ColorScheme.BRAND_ORANGE, width);
		Ui.onClick(link, () -> LinkBrowser.browse(task.getWiki()));
		parent.add(link);
	}

	/** Coloured by whether the account meets it without a boost. */
	static JTextArea requirement(Requirement requirement, AccountSnapshot account, int width)
	{
		Color color = account == null ? Color.WHITE
			: Ui.color(requirement.evaluate(account, BoostPool.none()).getOutcome());
		return Ui.small("- " + requirement.describe(), color, width);
	}

	private static void item(JPanel parent, ItemNeed need, AccountSnapshot account, int width)
	{
		String name = (need.getQuantity() > 1 ? String.format(Locale.ENGLISH, "%,d x ", need.getQuantity()) : "")
			+ need.getItem().getDisplayName() + (need.isOptional() ? " (optional)" : "");
		boolean found = account != null && account.count(need.getItem()).total() >= need.getQuantity();
		parent.add(Ui.small("- " + name + (account == null ? "" : ": " + where(need, account)),
			found ? Ui.color(Outcome.MET) : Color.WHITE, width));
		if (!need.getNote().isEmpty())
		{
			parent.add(Ui.small("  " + need.getNote(), Ui.MUTED, width));
		}
	}

	private static String where(ItemNeed need, AccountSnapshot account)
	{
		ItemCount count = account.count(need.getItem());
		if (count.getEquipment() >= need.getQuantity())
		{
			return "worn";
		}
		if (count.getInventory() >= need.getQuantity())
		{
			return "in inventory";
		}
		if (count.getBank() >= need.getQuantity())
		{
			return "in bank";
		}
		String unseen = account.isBankSeen() ? "" : ", open your bank to check it";
		return count.total() == 0 ? "not found" + unseen
			: String.format(Locale.ENGLISH, "found %,d", count.total()) + unseen;
	}

	private static void list(JPanel parent, String title, List<String> lines, int width)
	{
		if (!lines.isEmpty())
		{
			heading(parent, title, width);
			lines.forEach(line -> parent.add(Ui.small("- " + line, Ui.MUTED, width)));
		}
	}

	private static void heading(JPanel parent, String title, int width)
	{
		parent.add(Box.createVerticalStrut(5));
		parent.add(Ui.small(title, ColorScheme.BRAND_ORANGE, width));
	}
}
