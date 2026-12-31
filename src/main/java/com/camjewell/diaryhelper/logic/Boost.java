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
 * Left out are boosts that only work inside a minigame or raid or on a boat, and skill capes, which take level 99.
 * Drinking or eating a second one doesn't add to the first, so only the largest counts.
 * The crystal saw is the exception: it is invisible and adds to the others, but only for things built with a saw.
 */
@Getter
public enum Boost
{
	ELVEN_DAWN("Elven dawn", DiaryItem.ELVEN_DAWN, 1, 0, Skill.AGILITY),
	SUNBEAM_ALE("Sunbeam ale", DiaryItem.SUNBEAM_ALE, 1, 0, Skill.AGILITY, Skill.STRENGTH),
	AGILITY_POTION("Agility potion or mix", DiaryItem.AGILITY_POTION, 3, 0, Skill.AGILITY),
	SUMMER_PIE("Summer pie", DiaryItem.SUMMER_PIE, 5, 0, Skill.AGILITY),
	DORGESH_KAAN_FOOD("Dorgesh-Kaan food (sushi, loach, mushrooms...)",
		DiaryItem.DORGESH_KAAN_FOOD, 1, 0, Skill.COOKING),
	WHIRLPOOL_SURPRISE("Whirlpool surprise", DiaryItem.WHIRLPOOL_SURPRISE, 2, 0, Skill.COOKING),
	CHEFS_DELIGHT("Chef's delight", DiaryItem.CHEFS_DELIGHT, 1, 5, Skill.COOKING),
	CHEFS_DELIGHT_MATURE("Chef's delight(m)", DiaryItem.CHEFS_DELIGHT_MATURE, 2, 5, Skill.COOKING),
	MUSHROOM_PIE("Mushroom pie", DiaryItem.MUSHROOM_PIE, 4, 0, Skill.CRAFTING),
	IXCOZTIC_WHITE("Ixcoztic white", DiaryItem.IXCOZTIC_WHITE, 1, 0, Skill.FARMING),
	CIDER("Cider", DiaryItem.CIDER, 1, 0, Skill.FARMING),
	CIDER_MATURE("Mature cider", DiaryItem.CIDER_MATURE, 2, 0, Skill.FARMING),
	GARDEN_PIE("Garden pie", DiaryItem.GARDEN_PIE, 3, 0, Skill.FARMING),
	CUP_OF_TEA_CLAY("Cup of tea (clay, own house)", null, 1, 0, Skill.CONSTRUCTION),
	CUP_OF_TEA("Cup of tea (porcelain, own house)", null, 2, 0, Skill.CONSTRUCTION),
	CUP_OF_TEA_TRIMMED("Cup of tea (trimmed, own house)", null, 3, 0, Skill.CONSTRUCTION),
	CRYSTAL_SAW("Crystal saw", DiaryItem.CRYSTAL_SAW, 3, 0, Skill.CONSTRUCTION),
	DEFENCE_POTION("Defence potion or mix", DiaryItem.DEFENCE_POTION, 3, 10, Skill.DEFENCE),
	SUPER_DEFENCE("Super defence, super combat, bastion or battlemage", DiaryItem.SUPER_DEFENCE, 5, 15, Skill.DEFENCE),
	CHILHUAC_RED("Chilhuac red", DiaryItem.CHILHUAC_RED, 1, 0, Skill.FIREMAKING),
	BARNACLE_BLASTER("Barnacle blaster", DiaryItem.BARNACLE_BLASTER, 1, 0, Skill.FISHING),
	TRAWLERS_TRUST("Trawler's trust", DiaryItem.TRAWLERS_TRUST, 2, 0, Skill.FISHING),
	FISHING_POTION("Fishing potion or mix", DiaryItem.FISHING_POTION, 3, 0, Skill.FISHING),
	FISH_PIE("Fish pie", DiaryItem.FISH_PIE, 3, 0, Skill.FISHING),
	HARPOON_SPECIAL("Dragon/infernal/crystal harpoon special", DiaryItem.HARPOON_SPECIAL, 3, 0, Skill.FISHING),
	ADMIRAL_PIE("Admiral pie", DiaryItem.ADMIRAL_PIE, 5, 0, Skill.FISHING),
	SUPER_FISHING_POTION("Super fishing potion", DiaryItem.SUPER_FISHING_POTION, 6, 0, Skill.FISHING),
	DRAGONFRUIT_PIE("Dragonfruit pie", DiaryItem.DRAGONFRUIT_PIE, 4, 0, Skill.FLETCHING),
	CHICHILIHUI_ROSE("Chichilihui ros\u00e9", DiaryItem.CHICHILIHUI_ROSE, 1, 0, Skill.HERBLORE),
	GREENMANS_ALE("Greenman's ale", DiaryItem.GREENMANS_ALE, 1, 0, Skill.HERBLORE),
	GREENMANS_ALE_MATURE("Greenman's ale(m)", DiaryItem.GREENMANS_ALE_MATURE, 2, 0, Skill.HERBLORE),
	BOTANICAL_PIE("Botanical pie", DiaryItem.BOTANICAL_PIE, 4, 0, Skill.HERBLORE),
	BLOODY_BRACER("Bloody bracer", DiaryItem.BLOODY_BRACER, 2, 0, Skill.HITPOINTS),
	GUTHIX_REST("Guthix rest", DiaryItem.GUTHIX_REST, 5, 0, Skill.HITPOINTS),
	SARADOMIN_BREW("Saradomin brew", DiaryItem.SARADOMIN_BREW, 2, 15, Skill.HITPOINTS),
	ELIDINIS_STATUETTE("Elidinis Statuette, Nardah", null, 7, 0, Skill.HITPOINTS),
	HADDOCK("Haddock", DiaryItem.HADDOCK, 0, 20, Skill.HITPOINTS),
	ANGLERFISH("Anglerfish", DiaryItem.ANGLERFISH, 2, 10, Skill.HITPOINTS),
	ARMADYL_BREW("Armadyl brew", DiaryItem.ARMADYL_BREW, 4, 10, Skill.RANGED, Skill.HITPOINTS),
	BLACKBIRD_RED("Blackbird red", DiaryItem.BLACKBIRD_RED, 1, 0, Skill.HUNTER),
	SAILORS_MIRAGE("Sailor's mirage", DiaryItem.SAILORS_MIRAGE, 1, 0, Skill.HUNTER),
	TRAPPERS_TIPPLE("Trapper's tipple", DiaryItem.TRAPPERS_TIPPLE, 2, 0, Skill.HUNTER),
	HUNTER_POTION("Hunter potion or mix", DiaryItem.HUNTER_POTION, 3, 0, Skill.HUNTER),
	SUPER_HUNTER_POTION("Super hunter potion", DiaryItem.SUPER_HUNTER_POTION, 6, 0, Skill.HUNTER),
	STEAMFORGE_BREW("Steamforge brew", DiaryItem.STEAMFORGE_BREW, 1, 0, Skill.MAGIC, Skill.MINING),
	KRAKEN_INK_STOUT("Kraken ink stout", DiaryItem.KRAKEN_INK_STOUT, 2, 0, Skill.MAGIC),
	MAGIC_ESSENCE("Magic essence or mix", DiaryItem.MAGIC_ESSENCE, 3, 0, Skill.MAGIC),
	WIZARDS_MIND_BOMB("Wizard's mind bomb", DiaryItem.WIZARDS_MIND_BOMB, 2, 2, Skill.MAGIC),
	WIZARDS_MIND_BOMB_MATURE("Mature wizard's mind bomb", DiaryItem.WIZARDS_MIND_BOMB_MATURE, 3, 2, Skill.MAGIC),
	MAGIC_POTION("Magic or battlemage potion", DiaryItem.MAGIC_POTION, 4, 0, Skill.MAGIC),
	ANCIENT_BREW("Ancient brew or mix", DiaryItem.ANCIENT_BREW, 2, 5, Skill.MAGIC),
	FORGOTTEN_BREW("Forgotten brew", DiaryItem.FORGOTTEN_BREW, 3, 8, Skill.MAGIC),
	IMBUED_HEART("Imbued heart", DiaryItem.IMBUED_HEART, 1, 10, Skill.MAGIC),
	SATURATED_HEART("Saturated heart", DiaryItem.SATURATED_HEART, 4, 10, Skill.MAGIC),
	BRAINDEATH_RUM("Braindeath 'rum'", DiaryItem.BRAINDEATH_RUM, 1, 0, Skill.MINING, Skill.STRENGTH),
	DWARVEN_STOUT("Dwarven stout", DiaryItem.DWARVEN_STOUT, 1, 0, Skill.MINING, Skill.SMITHING),
	DWARVEN_STOUT_MATURE("Dwarven stout(m)", DiaryItem.DWARVEN_STOUT_MATURE, 2, 0, Skill.MINING, Skill.SMITHING),
	PICKAXE_SPECIAL("Dragon/infernal/crystal/3rd age pickaxe special", DiaryItem.PICKAXE_SPECIAL, 3, 0, Skill.MINING),
	PRAYER_ALTAR("Edgeville Monastery or Nature Grotto altar", null, 2, 0, Skill.PRAYER),
	PERILDANCE_BITTER("Perildance bitter", DiaryItem.PERILDANCE_BITTER, 2, 0, Skill.RANGED, Skill.STRENGTH),
	LIZARDKICKER("Lizardkicker", DiaryItem.LIZARDKICKER, 4, 0, Skill.RANGED),
	RANGING_POTION("Ranging or bastion potion", DiaryItem.RANGING_POTION, 4, 10, Skill.RANGED),
	METZTONALLI_WHITE("Metztonalli white", DiaryItem.METZTONALLI_WHITE, 1, 0, Skill.RUNECRAFT),
	IMPERIAL_ROSE("Imperial ros\u00e9", DiaryItem.IMPERIAL_ROSE, 1, 0, Skill.SLAYER),
	KRAKEN_COLADA("Kraken colada", DiaryItem.KRAKEN_COLADA, 1, 0, Skill.SLAYER),
	SLAYERS_RESPITE("Slayer's respite", DiaryItem.SLAYERS_RESPITE, 2, 0, Skill.SLAYER),
	SLAYERS_RESPITE_MATURE("Mature slayer's respite", DiaryItem.SLAYERS_RESPITE_MATURE, 4, 0, Skill.SLAYER),
	WILD_PIE("Wild pie", DiaryItem.WILD_PIE, 5, 0, Skill.SLAYER, Skill.RANGED),
	KOVACS_GROG("Kovac's grog", DiaryItem.KOVACS_GROG, 4, 0, Skill.SMITHING),
	JANGERBERRIES("Jangerberries", DiaryItem.JANGERBERRIES, 1, 0, Skill.STRENGTH),
	BEER("Beer", DiaryItem.BEER, 1, 2, Skill.STRENGTH),
	TBONE_STEAK("Cooked t-bone steak", DiaryItem.TBONE_STEAK, 2, 0, Skill.STRENGTH),
	GROG("Grog", DiaryItem.GROG, 1, 4, Skill.STRENGTH),
	SPIRITS("Brandy, Karamjan rum, sun-shine, moon-lite or short green guy", DiaryItem.SPIRITS, 1, 5, Skill.STRENGTH),
	WIZARD_BLIZZARD("Wizard blizzard", DiaryItem.WIZARD_BLIZZARD, 1, 6, Skill.STRENGTH),
	BLOOD_PINT("Blood pint", DiaryItem.BLOOD_PINT, 2, 4, Skill.STRENGTH),
	GNOME_COCKTAIL("Blurberry special, drunk dragon or choc saturday", DiaryItem.GNOME_COCKTAIL, 2, 5, Skill.STRENGTH),
	KEG_OF_BEER("Keg of beer", DiaryItem.KEG_OF_BEER, 2, 10, Skill.STRENGTH),
	ZAMORAK_BREW("Zamorak brew or mix", DiaryItem.ZAMORAK_BREW, 2, 12, Skill.STRENGTH),
	BLACK_WARLOCK("Black warlock or mix", DiaryItem.BLACK_WARLOCK, 4, 15, Skill.STRENGTH),
	/** At least 10: it adds more for the levels it drains. */
	DRAGON_BATTLEAXE("Dragon battleaxe special", DiaryItem.DRAGON_BATTLEAXE, 10, 0, Skill.STRENGTH),
	STRENGTH_POTION("Strength or combat potion", DiaryItem.STRENGTH_POTION, 3, 10, Skill.STRENGTH),
	SUPER_STRENGTH("Super strength or super combat", DiaryItem.SUPER_STRENGTH, 5, 15, Skill.STRENGTH),
	SPRING_SQIRKJUICE("Spring sq'irkjuice", DiaryItem.SPRING_SQIRKJUICE, 1, 0, Skill.THIEVING),
	BANDITS_BREW("Bandit's brew", DiaryItem.BANDITS_BREW, 1, 0, Skill.THIEVING),
	AUTUMN_SQIRKJUICE("Autumn sq'irkjuice", DiaryItem.AUTUMN_SQIRKJUICE, 2, 0, Skill.THIEVING),
	SUMMER_SQIRKJUICE("Summer sq'irkjuice", DiaryItem.SUMMER_SQIRKJUICE, 3, 0, Skill.THIEVING),
	ECLIPSE_RED("Eclipse red", DiaryItem.ECLIPSE_RED, 1, 0, Skill.WOODCUTTING),
	AXEMANS_FOLLY("Axeman's folly", DiaryItem.AXEMANS_FOLLY, 1, 0, Skill.WOODCUTTING),
	AXEMANS_FOLLY_MATURE("Axeman's folly(m)", DiaryItem.AXEMANS_FOLLY_MATURE, 2, 0, Skill.WOODCUTTING),
	AXE_SPECIAL("Dragon/infernal/crystal/3rd age axe special", DiaryItem.AXE_SPECIAL, 3, 0, Skill.WOODCUTTING),
	KEBAB("Kebab (random)", DiaryItem.KEBAB, 2, 0, true, EnumSet.of(Skill.STRENGTH)),
	POISON_CHALICE("Poison chalice (random)",
		DiaryItem.POISON_CHALICE, 1, 0, true, EnumSet.of(Skill.CRAFTING, Skill.THIEVING, Skill.STRENGTH)),
	OLDAK("Oldak in Dorgesh-Kaan (random)", null, 2, 0, true, EnumSet.of(Skill.RUNECRAFT, Skill.MAGIC)),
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
		switch (this)
		{
			case WILD_PIE:
				return skill == Skill.RANGED ? 4 : flat;
			case BRAINDEATH_RUM:
				return skill == Skill.STRENGTH ? 3 : flat;
			case POISON_CHALICE:
				return skill == Skill.STRENGTH ? 4 : flat;
			case ARMADYL_BREW:
				return (skill == Skill.HITPOINTS ? 2 : flat) + baseLevel * percent / 100;
			case HADDOCK:
				return Math.min(10, baseLevel * percent / 100);
			case ANGLERFISH:
				return flat + baseLevel * percent / 100 + baseLevel / 25 * 2 + baseLevel / 93 * 5;
			default:
				return flat + baseLevel * percent / 100;
		}
	}

	/** Shown in the config list. */
	@Override
	public String toString()
	{
		return displayName;
	}
}
