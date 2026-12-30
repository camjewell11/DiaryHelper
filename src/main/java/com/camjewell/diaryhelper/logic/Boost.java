package com.camjewell.diaryhelper.logic;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import lombok.Getter;
import net.runelite.api.Skill;

/**
 * Visible temporary boosts, from the OSRS Wiki's "Temporary skill boost" tables. Invisible boosts don't help with
 * requirements. The amount is {@code flat + floor(base level * percent / 100)}.
 * Drinking or eating a second one doesn't add to the first, so only the largest counts.
 * The crystal saw is the exception: it is invisible and adds to the others, but only for things built with a saw.
 */
@Getter
public enum Boost
{
	AGILITY_POTION("Agility potion", 3, 0, Skill.AGILITY),
	SUMMER_PIE("Summer pie", 5, 0, Skill.AGILITY),
	CHEFS_DELIGHT("Chef's delight", 1, 5, Skill.COOKING),
	CHEFS_DELIGHT_MATURE("Chef's delight(m)", 2, 5, Skill.COOKING),
	MUSHROOM_PIE("Mushroom pie", 4, 0, Skill.CRAFTING),
	CIDER("Cider", 1, 0, Skill.FARMING),
	CIDER_MATURE("Mature cider", 2, 0, Skill.FARMING),
	GARDEN_PIE("Garden pie", 3, 0, Skill.FARMING),
	CUP_OF_TEA("Cup of tea (porcelain, own house)", 2, 0, Skill.CONSTRUCTION),
	CUP_OF_TEA_TRIMMED("Cup of tea (trimmed, own house)", 3, 0, Skill.CONSTRUCTION),
	CRYSTAL_SAW("Crystal saw", 3, 0, Skill.CONSTRUCTION),
	DEFENCE_POTION("Defence potion", 3, 10, Skill.DEFENCE),
	SUPER_DEFENCE("Super defence", 5, 15, Skill.DEFENCE),
	CHILHUAC_RED("Chilhuac red", 1, 0, Skill.FIREMAKING),
	FISHING_POTION("Fishing potion", 3, 0, Skill.FISHING),
	FISH_PIE("Fish pie", 3, 0, Skill.FISHING),
	HARPOON_SPECIAL("Dragon/infernal/crystal harpoon special", 3, 0, Skill.FISHING),
	ADMIRAL_PIE("Admiral pie", 5, 0, Skill.FISHING),
	SUPER_FISHING_POTION("Super fishing potion", 6, 0, Skill.FISHING),
	DRAGONFRUIT_PIE("Dragonfruit pie", 4, 0, Skill.FLETCHING),
	GREENMANS_ALE("Greenman's ale", 1, 0, Skill.HERBLORE),
	GREENMANS_ALE_MATURE("Greenman's ale(m)", 2, 0, Skill.HERBLORE),
	BOTANICAL_PIE("Botanical pie", 4, 0, Skill.HERBLORE),
	GUTHIX_REST("Guthix rest", 5, 0, Skill.HITPOINTS),
	SARADOMIN_BREW("Saradomin brew", 2, 15, Skill.HITPOINTS),
	TRAPPERS_TIPPLE("Trapper's tipple", 2, 0, Skill.HUNTER),
	HUNTER_POTION("Hunter potion", 3, 0, Skill.HUNTER),
	SUPER_HUNTER_POTION("Super hunter potion", 6, 0, Skill.HUNTER),
	WIZARDS_MIND_BOMB("Wizard's mind bomb", 2, 2, Skill.MAGIC),
	WIZARDS_MIND_BOMB_MATURE("Mature wizard's mind bomb", 3, 2, Skill.MAGIC),
	MAGIC_POTION("Magic potion", 4, 0, Skill.MAGIC),
	ANCIENT_BREW("Ancient brew", 2, 5, Skill.MAGIC),
	FORGOTTEN_BREW("Forgotten brew", 3, 8, Skill.MAGIC),
	IMBUED_HEART("Imbued heart", 1, 10, Skill.MAGIC),
	SATURATED_HEART("Saturated heart", 4, 10, Skill.MAGIC),
	DWARVEN_STOUT("Dwarven stout", 1, 0, Skill.MINING, Skill.SMITHING),
	DWARVEN_STOUT_MATURE("Dwarven stout(m)", 2, 0, Skill.MINING, Skill.SMITHING),
	PICKAXE_SPECIAL("Dragon/infernal/crystal pickaxe special", 3, 0, Skill.MINING),
	PRAYER_ALTAR("Edgeville Monastery or Nature Grotto altar", 2, 0, Skill.PRAYER),
	RANGING_POTION("Ranging potion", 4, 10, Skill.RANGED),
	METZTONALLI_WHITE("Metztonalli white", 1, 0, Skill.RUNECRAFT),
	SLAYERS_RESPITE("Slayer's respite", 2, 0, Skill.SLAYER),
	SLAYERS_RESPITE_MATURE("Mature slayer's respite", 4, 0, Skill.SLAYER),
	WILD_PIE("Wild pie", 5, 0, Skill.SLAYER, Skill.RANGED),
	KOVACS_GROG("Kovac's grog", 4, 0, Skill.SMITHING),
	STRENGTH_POTION("Strength potion", 3, 10, Skill.STRENGTH),
	SUPER_STRENGTH("Super strength", 5, 15, Skill.STRENGTH),
	BANDITS_BREW("Bandit's brew", 1, 0, Skill.THIEVING),
	AUTUMN_SQIRKJUICE("Autumn sq'irkjuice", 2, 0, Skill.THIEVING),
	SUMMER_SQIRKJUICE("Summer sq'irkjuice", 3, 0, Skill.THIEVING),
	AXEMANS_FOLLY("Axeman's folly", 1, 0, Skill.WOODCUTTING),
	AXEMANS_FOLLY_MATURE("Axeman's folly(m)", 2, 0, Skill.WOODCUTTING),
	AXE_SPECIAL("Dragon/infernal/crystal axe special", 3, 0, Skill.WOODCUTTING),
	/** Between -5 and +5, so its amount is only ever a possibility. */
	SPICY_STEW("Spicy stew (random)", 5, 0, true, EnumSet.complementOf(EnumSet.of(Skill.HITPOINTS)));

	private final String displayName;
	private final int flat;
	private final int percent;
	private final boolean random;
	private final Set<Skill> skills;

	Boost(String displayName, int flat, int percent, Skill... skills)
	{
		this(displayName, flat, percent, false, EnumSet.copyOf(Arrays.asList(skills)));
	}

	Boost(String displayName, int flat, int percent, boolean random, Set<Skill> skills)
	{
		this.displayName = displayName;
		this.flat = flat;
		this.percent = percent;
		this.random = random;
		this.skills = Collections.unmodifiableSet(skills);
	}

	/** The boost at this base level; for a random boost, the most it can give. */
	public int amount(Skill skill, int baseLevel)
	{
		if (this == WILD_PIE && skill == Skill.RANGED)
		{
			return 4;
		}
		return flat + baseLevel * percent / 100;
	}

	/** Shown in the config list. */
	@Override
	public String toString()
	{
		return displayName;
	}
}
