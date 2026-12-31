package com.camjewell.diaryhelper.ui;

import com.camjewell.diaryhelper.data.DiaryItem;
import com.camjewell.diaryhelper.data.DiaryTask;
import com.camjewell.diaryhelper.data.ItemNeed;
import com.camjewell.diaryhelper.logic.AccountSnapshot;
import com.camjewell.diaryhelper.logic.BoostGuide;
import com.camjewell.diaryhelper.logic.BoostPool;
import com.camjewell.diaryhelper.logic.ItemCount;
import com.camjewell.diaryhelper.logic.Outcome;
import com.camjewell.diaryhelper.logic.Requirement;
import com.camjewell.diaryhelper.logic.Requirements;
import com.camjewell.diaryhelper.logic.TaskFacts;
import java.awt.Color;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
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

	static void build(JPanel parent, DiaryTask task, boolean completed, AccountSnapshot account, int width)
	{
		if (!task.getRequirements().isEmpty())
		{
			heading(parent, "Requirements", width);
			for (Requirement requirement : task.getRequirements())
			{
				parent.add(requirement(requirement, account, width));
			}
		}
		if (!completed && account != null)
		{
			boosts(parent, task, account, width);
			gear(parent, task, account, width);
		}
		if (!task.getItems().isEmpty())
		{
			heading(parent, "Items", width);
			for (ItemNeed need : task.getItems())
			{
				item(parent, "- ", need, account, width);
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

	/** Coloured by whether the account meets it, could with a boost, or neither. */
	static JTextArea requirement(Requirement requirement, AccountSnapshot account, int width)
	{
		Color color = account == null ? Color.WHITE
			: Ui.color(requirement.evaluate(account, BoostPool.none()).withEveryBoost());
		return Ui.small("- " + requirement.describe(), color, width);
	}

	/** Every item whose amount shows in the task's details. */
	static Set<DiaryItem> items(DiaryTask task, AccountSnapshot account)
	{
		Set<DiaryItem> items = EnumSet.noneOf(DiaryItem.class);
		task.getItems().forEach(need -> items.add(need.getItem()));
		items.addAll(gear(task));
		BoostGuide.levels(task.getRequirements(), account).forEach(level -> BoostGuide.options(level, account)
			.forEach(option -> option.getItems().forEach(need -> items.add(need.getItem()))));
		return items;
	}

	private static void boosts(JPanel parent, DiaryTask task, AccountSnapshot account, int width)
	{
		for (Requirements.SkillLevel level : BoostGuide.levels(task.getRequirements(), account))
		{
			List<BoostGuide.Option> options = BoostGuide.options(level, account);
			if (options.isEmpty())
			{
				continue;
			}
			int gap = level.getLevel() - account.getLevels().get(level.getSkill());
			heading(parent, "Boosts for " + level.getLevel() + " " + level.getSkill().getName() + " (needs +" + gap + ")",
				width);
			boolean enough = true;
			for (BoostGuide.Option option : options)
			{
				if (enough && !option.isEnough())
				{
					enough = false;
					parent.add(Ui.small("Not enough alone:", Ui.MUTED, width));
				}
				boost(parent, option, account, width);
			}
		}
	}

	private static void boost(JPanel parent, BoostGuide.Option option, AccountSnapshot account, int width)
	{
		String text = "- " + option.getName() + (option.isRandom() ? ", up to +" : ", +") + option.getAmount();
		Color color = !option.isEnough() ? Ui.MUTED
			: option.isAvailable() ? Ui.color(Outcome.MET) : Color.WHITE;
		if (option.getItems().size() == 1)
		{
			text += ": " + where(option.getItems().get(0), account);
		}
		parent.add(Ui.small(text, color, width));
		if (option.getItems().size() > 1)
		{
			option.getItems().forEach(need -> item(parent, "   ", need, account, width));
		}
		if (!option.getNote().isEmpty())
		{
			parent.add(Ui.small("   " + option.getNote(), Ui.MUTED, width));
		}
	}

	/** The pieces that lower a level, such as the Raiments of the Eye. */
	private static void gear(JPanel parent, DiaryTask task, AccountSnapshot account, int width)
	{
		Set<DiaryItem> gear = gear(task);
		if (gear.isEmpty())
		{
			return;
		}
		heading(parent, "Gear that lowers the level", width);
		gear.forEach(piece -> item(parent, "- ", new ItemNeed(piece, 1, false, ""), account, width));
	}

	private static Set<DiaryItem> gear(DiaryTask task)
	{
		Set<DiaryItem> gear = new LinkedHashSet<>();
		TaskFacts.find(task, Requirements.OwnedGear.class).forEach(owned -> gear.addAll(owned.getGear()));
		task.getItems().forEach(need -> gear.remove(need.getItem()));
		return gear;
	}

	private static void item(JPanel parent, String bullet, ItemNeed need, AccountSnapshot account, int width)
	{
		String name = (need.getQuantity() > 1 ? String.format(Locale.ENGLISH, "%,d x ", need.getQuantity()) : "")
			+ need.getItem().getDisplayName() + (need.isOptional() ? " (optional)" : "");
		boolean found = account != null && account.count(need.getItem()).total() >= need.getQuantity();
		parent.add(Ui.small(bullet + name + (account == null ? "" : ": " + where(need, account)),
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
