package com.camjewell.diaryhelper.logic;

import com.camjewell.diaryhelper.data.DiaryItem;
import com.camjewell.diaryhelper.data.ItemNeed;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import lombok.Value;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;

/**
 * Lists what can boost a level, whether it is enough, and whether the player has it. This only informs: which boosts count
 * towards a task's status is up to {@link BoostPool}.
 */
public final class BoostGuide
{
	private static final int MOST_SPICE = 3;

	private BoostGuide()
	{
	}

	@Value
	public static class Option
	{
		String name;
		/** The most it adds. */
		int amount;
		boolean random;
		/** Whether the most it adds reaches the level. */
		boolean enough;
		/** Everything it takes; empty when it isn't an item. */
		List<ItemNeed> items;
		/** Something else to know, or empty. */
		String note;
		boolean available;
	}

	/**
	 * The levels a boost could still help with, including those in "any of" groups. Requirements that are already met
	 * are left out.
	 */
	public static Set<Requirements.SkillLevel> levels(Collection<Requirement> requirements, AccountSnapshot account)
	{
		Set<Requirements.SkillLevel> levels = new LinkedHashSet<>();
		for (Requirement requirement : requirements)
		{
			if (requirement.evaluate(account, BoostPool.none()).getOutcome() == Outcome.MET)
			{
				continue;
			}
			if (requirement instanceof Requirements.SkillLevel)
			{
				Requirements.SkillLevel level = (Requirements.SkillLevel) requirement;
				if (level.isBoostable() && account.getLevels().containsKey(level.getSkill()))
				{
					levels.add(level);
				}
			}
			levels.addAll(levels(requirement.children(), account));
		}
		return levels;
	}

	/**
	 * Every boost for the skill. First those that are enough: what the player has, then guaranteed before random, then
	 * the smallest. After them the rest, largest first.
	 */
	public static List<Option> options(Requirements.SkillLevel need, AccountSnapshot account)
	{
		Skill skill = need.getSkill();
		int level = account.getLevels().getOrDefault(skill, 0);
		int gap = need.getLevel() - level;
		int saw = need.isSaw() ? Boost.CRYSTAL_SAW.amount(skill, level) : 0;

		List<Option> options = new ArrayList<>();
		if (saw > 0)
		{
			options.add(option(Boost.CRYSTAL_SAW, saw, false, gap, need, account));
		}
		for (Boost boost : Boost.values())
		{
			if (boost == Boost.CRYSTAL_SAW || !boost.getSkills().contains(skill)
				|| !need.isHouse() && BoostPool.OWN_HOUSE_ONLY.contains(boost))
			{
				continue;
			}
			int amount = boost.amount(skill, level);
			boolean withSaw = amount < gap && saw > 0 && saw < gap && amount + saw >= gap;
			options.add(option(boost, withSaw ? amount + saw : amount, withSaw, gap, need, account));
		}
		options.sort(Comparator.comparing((Option option) -> !option.isEnough())
			.thenComparing(option -> option.isEnough() && !option.isAvailable())
			.thenComparing(option -> option.isEnough() && option.isRandom())
			.thenComparingInt(option -> option.isEnough() ? option.getAmount() : -option.getAmount()));
		return options;
	}

	private static Option option(Boost boost, int amount, boolean withSaw, int gap, Requirements.SkillLevel need,
		AccountSnapshot account)
	{
		List<ItemNeed> items = new ArrayList<>();
		Quest quest = quest(boost);
		boolean usable = quest == null || account.getQuests().get(quest) == QuestState.FINISHED;
		String note = usable ? "" : "Needs " + quest.getName();
		if (boost == Boost.SPICY_STEW)
		{
			DiaryItem spice = spice(need.getSkill());
			items.add(item(DiaryItem.PLAIN_STEW, 1));
			if (spice != null)
			{
				items.add(item(spice, doses(withSaw ? gap - Boost.CRYSTAL_SAW.getFlat() : gap)));
			}
		}
		else if (boost.getItem() != null)
		{
			items.add(item(boost.getItem(), 1));
		}
		if (withSaw)
		{
			items.add(item(DiaryItem.CRYSTAL_SAW, 1));
		}
		boolean owned = boost == Boost.SPICY_STEW || boost.getItem() != null;
		for (ItemNeed part : items)
		{
			owned &= account.count(part.getItem()).total() >= part.getQuantity();
		}
		return new Option(boost.getDisplayName() + (withSaw ? " + " + Boost.CRYSTAL_SAW.getDisplayName() : ""), amount,
			boost.isRandom(), amount >= gap, Collections.unmodifiableList(items), note, owned && usable);
	}

	@Nullable
	private static Quest quest(Boost boost)
	{
		switch (boost)
		{
			case SPICY_STEW:
				return Quest.RECIPE_FOR_DISASTER__EVIL_DAVE;
			case OLDAK:
				return Quest.DEATH_TO_THE_DORGESHUUN;
			case ELIDINIS_STATUETTE:
				return Quest.SPIRITS_OF_THE_ELID;
			default:
				return null;
		}
	}

	private static ItemNeed item(DiaryItem item, int quantity)
	{
		return new ItemNeed(item, quantity, false, "");
	}

	/** The fewest doses that can give the boost: a stew gives up to twice its doses, minus one. */
	static int doses(int boost)
	{
		return Math.min(MOST_SPICE, boost / 2 + 1);
	}

	/** Which spice changes the skill, from the OSRS Wiki's page on spicy stews. */
	@Nullable
	static DiaryItem spice(Skill skill)
	{
		switch (skill)
		{
			case ATTACK:
			case STRENGTH:
			case DEFENCE:
			case RANGED:
			case MAGIC:
				return DiaryItem.RED_SPICE;
			case SMITHING:
			case CRAFTING:
			case FLETCHING:
			case RUNECRAFT:
			case COOKING:
			case CONSTRUCTION:
			case FIREMAKING:
				return DiaryItem.ORANGE_SPICE;
			case AGILITY:
			case HUNTER:
			case SLAYER:
			case THIEVING:
			case PRAYER:
			case SAILING:
				return DiaryItem.YELLOW_SPICE;
			case WOODCUTTING:
			case FARMING:
			case FISHING:
			case MINING:
			case HERBLORE:
				return DiaryItem.BROWN_SPICE;
			default:
				return null;
		}
	}
}
