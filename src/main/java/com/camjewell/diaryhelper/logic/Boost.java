package com.camjewell.diaryhelper.logic;

import com.camjewell.diaryhelper.data.DiaryItem;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import javax.annotation.Nullable;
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
	AGILITY_POTION("Agility potion", DiaryItem.AGILITY_POTION, 3, 0, Skill.AGILITY),
	SUMMER_PIE("Summer pie", DiaryItem.SUMMER_PIE, 5, 0, Skill.AGILITY),
	CHEFS_DELIGHT("Chef's delight", DiaryItem.CHEFS_DELIGHT, 1, 5, Skill.COOKING),
	CHEFS_DELIGHT_MATURE("Chef's delight(m)", DiaryItem.CHEFS_DELIGHT_MATURE, 2, 5, Skill.COOKING),
	MUSHROOM_PIE("Mushroom pie", DiaryItem.MUSHROOM_PIE, 4, 0, Skill.CRAFTING),
	CIDER("Cider", DiaryItem.CIDER, 1, 0, Skill.FARMING),
	CIDER_MATURE("Mature cider", DiaryItem.CIDER_MATURE, 2, 0, Skill.FARMING),
	GARDEN_PIE("Garden pie", DiaryItem.GARDEN_PIE, 3, 0, Skill.FARMING),
	CUP_OF_TEA("Cup of tea (porcelain, own house)", null, 2, 0, Skill.CONSTRUCTION),
	CUP_OF_TEA_TRIMMED("Cup of tea (trimmed, own house)", null, 3, 0, Skill.CONSTRUCTION),
	CRYSTAL_SAW("Crystal saw", DiaryItem.CRYSTAL_SAW, 3, 0, Skill.CONSTRUCTION),
	DEFENCE_POTION("Defence potion", DiaryItem.DEFENCE_POTION, 3, 10, Skill.DEFENCE),
	SUPER_DEFENCE("Super defence", DiaryItem.SUPER_DEFENCE, 5, 15, Skill.DEFENCE),
	CHILHUAC_RED("Chilhuac red", DiaryItem.CHILHUAC_RED, 1, 0, Skill.FIREMAKING),
	FISHING_POTION("Fishing potion", DiaryItem.FISHING_POTION, 3, 0, Skill.FISHING),
	FISH_PIE("Fish pie", DiaryItem.FISH_PIE, 3, 0, Skill.FISHING),
	HARPOON_SPECIAL("Dragon/infernal/crystal harpoon special", DiaryItem.HARPOON_SPECIAL, 3, 0, Skill.FISHING),
	ADMIRAL_PIE("Admiral pie", DiaryItem.ADMIRAL_PIE, 5, 0, Skill.FISHING),
	SUPER_FISHING_POTION("Super fishing potion", DiaryItem.SUPER_FISHING_POTION, 6, 0, Skill.FISHING),
	DRAGONFRUIT_PIE("Dragonfruit pie", DiaryItem.DRAGONFRUIT_PIE, 4, 0, Skill.FLETCHING),
	GREENMANS_ALE("Greenman's ale", DiaryItem.GREENMANS_ALE, 1, 0, Skill.HERBLORE),
	GREENMANS_ALE_MATURE("Greenman's ale(m)", DiaryItem.GREENMANS_ALE_MATURE, 2, 0, Skill.HERBLORE),
	BOTANICAL_PIE("Botanical pie", DiaryItem.BOTANICAL_PIE, 4, 0, Skill.HERBLORE),
	GUTHIX_REST("Guthix rest", DiaryItem.GUTHIX_REST, 5, 0, Skill.HITPOINTS),
	SARADOMIN_BREW("Saradomin brew", DiaryItem.SARADOMIN_BREW, 2, 15, Skill.HITPOINTS),
	TRAPPERS_TIPPLE("Trapper's tipple", DiaryItem.TRAPPERS_TIPPLE, 2, 0, Skill.HUNTER),
	HUNTER_POTION("Hunter potion", DiaryItem.HUNTER_POTION, 3, 0, Skill.HUNTER),
	SUPER_HUNTER_POTION("Super hunter potion", DiaryItem.SUPER_HUNTER_POTION, 6, 0, Skill.HUNTER),
	WIZARDS_MIND_BOMB("Wizard's mind bomb", DiaryItem.WIZARDS_MIND_BOMB, 2, 2, Skill.MAGIC),
	WIZARDS_MIND_BOMB_MATURE("Mature wizard's mind bomb", DiaryItem.WIZARDS_MIND_BOMB_MATURE, 3, 2, Skill.MAGIC),
	MAGIC_POTION("Magic potion", DiaryItem.MAGIC_POTION, 4, 0, Skill.MAGIC),
	ANCIENT_BREW("Ancient brew", DiaryItem.ANCIENT_BREW, 2, 5, Skill.MAGIC),
	FORGOTTEN_BREW("Forgotten brew", DiaryItem.FORGOTTEN_BREW, 3, 8, Skill.MAGIC),
	IMBUED_HEART("Imbued heart", DiaryItem.IMBUED_HEART, 1, 10, Skill.MAGIC),
	SATURATED_HEART("Saturated heart", DiaryItem.SATURATED_HEART, 4, 10, Skill.MAGIC),
	DWARVEN_STOUT("Dwarven stout", DiaryItem.DWARVEN_STOUT, 1, 0, Skill.MINING, Skill.SMITHING),
	DWARVEN_STOUT_MATURE("Dwarven stout(m)", DiaryItem.DWARVEN_STOUT_MATURE, 2, 0, Skill.MINING, Skill.SMITHING),
	PICKAXE_SPECIAL("Dragon/infernal/crystal/3rd age pickaxe special", DiaryItem.PICKAXE_SPECIAL, 3, 0, Skill.MINING),
	PRAYER_ALTAR("Edgeville Monastery or Nature Grotto altar", null, 2, 0, Skill.PRAYER),
	RANGING_POTION("Ranging potion", DiaryItem.RANGING_POTION, 4, 10, Skill.RANGED),
	METZTONALLI_WHITE("Metztonalli white", DiaryItem.METZTONALLI_WHITE, 1, 0, Skill.RUNECRAFT),
	SLAYERS_RESPITE("Slayer's respite", DiaryItem.SLAYERS_RESPITE, 2, 0, Skill.SLAYER),
	SLAYERS_RESPITE_MATURE("Mature slayer's respite", DiaryItem.SLAYERS_RESPITE_MATURE, 4, 0, Skill.SLAYER),
	WILD_PIE("Wild pie", DiaryItem.WILD_PIE, 5, 0, Skill.SLAYER, Skill.RANGED),
	KOVACS_GROG("Kovac's grog", DiaryItem.KOVACS_GROG, 4, 0, Skill.SMITHING),
	STRENGTH_POTION("Strength potion", DiaryItem.STRENGTH_POTION, 3, 10, Skill.STRENGTH),
	SUPER_STRENGTH("Super strength", DiaryItem.SUPER_STRENGTH, 5, 15, Skill.STRENGTH),
	BANDITS_BREW("Bandit's brew", DiaryItem.BANDITS_BREW, 1, 0, Skill.THIEVING),
	AUTUMN_SQIRKJUICE("Autumn sq'irkjuice", DiaryItem.AUTUMN_SQIRKJUICE, 2, 0, Skill.THIEVING),
	SUMMER_SQIRKJUICE("Summer sq'irkjuice", DiaryItem.SUMMER_SQIRKJUICE, 3, 0, Skill.THIEVING),
	AXEMANS_FOLLY("Axeman's folly", DiaryItem.AXEMANS_FOLLY, 1, 0, Skill.WOODCUTTING),
	AXEMANS_FOLLY_MATURE("Axeman's folly(m)", DiaryItem.AXEMANS_FOLLY_MATURE, 2, 0, Skill.WOODCUTTING),
	AXE_SPECIAL("Dragon/infernal/crystal/3rd age axe special", DiaryItem.AXE_SPECIAL, 3, 0, Skill.WOODCUTTING),
	/** Between -5 and +5, so its amount is only ever a possibility. */
	SPICY_STEW("Spicy stew (random)", null, 5, 0, true, EnumSet.complementOf(EnumSet.of(Skill.HITPOINTS)));

	private final String displayName;
	/** The item that gives the boost, or null when it is more than carrying one item. */
	@Nullable
	private final DiaryItem item;
	private final int flat;
	private final int percent;
	private final boolean random;
	private final Set<Skill> skills;

	Boost(String displayName, DiaryItem item, int flat, int percent, Skill... skills)
	{
		this(displayName, item, flat, percent, false, EnumSet.copyOf(Arrays.asList(skills)));
	}

	Boost(String displayName, DiaryItem item, int flat, int percent, boolean random, Set<Skill> skills)
	{
		this.displayName = displayName;
		this.item = item;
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
