package com.camjewell.diaryhelper.logic;

import com.camjewell.diaryhelper.Fixtures;
import com.camjewell.diaryhelper.data.DiaryItem;
import com.camjewell.diaryhelper.data.DiaryTask;
import com.camjewell.diaryhelper.data.ItemNeed;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class BoostGuideTest
{
	private static final AccountSnapshot LEVEL_50 = Fixtures.account(50, QuestState.FINISHED);

	private static AccountSnapshot with(AccountSnapshot account, DiaryItem item, int amount)
	{
		return account.toBuilder().item(item, new ItemCount(0, 0, amount)).build();
	}

	private static List<String> names(List<BoostGuide.Option> options)
	{
		return options.stream().filter(BoostGuide.Option::isEnough).map(BoostGuide.Option::getName).collect(Collectors.toList());
	}

	private static Requirements.SkillLevel level(Skill skill, int level)
	{
		return new Requirements.SkillLevel(skill, level, true, false, false);
	}

	@Test
	public void listsWhatIsEnoughWithOwnedBoostsFirst()
	{
		Requirements.SkillLevel fishing = level(Skill.FISHING, 54);
		assertEquals(List.of("Admiral pie", "Super fishing potion", "Spicy stew (random)"),
			names(BoostGuide.options(fishing, LEVEL_50)));
		BoostGuide.Option first = BoostGuide.options(fishing, with(LEVEL_50, DiaryItem.SUPER_FISHING_POTION, 1)).get(0);
		assertEquals("Super fishing potion", first.getName());
		assertTrue(first.isAvailable());
		assertEquals(List.of(), names(BoostGuide.options(level(Skill.FISHING, 60), LEVEL_50)));
	}

	@Test
	public void boostsThatAreNotEnoughComeLast()
	{
		List<BoostGuide.Option> options = BoostGuide.options(level(Skill.SMITHING, 53), LEVEL_50);
		assertEquals(List.of("Kovac's grog", "Spicy stew (random)", "Dwarven stout(m)", "Dwarven stout"),
			options.stream().map(BoostGuide.Option::getName).collect(Collectors.toList()));
		assertEquals(List.of(true, true, false, false),
			options.stream().map(BoostGuide.Option::isEnough).collect(Collectors.toList()));
	}

	/** Every boostable level in the diaries has a boost that isn't random, except Construction outside a house. */
	@Test
	public void everyBoostableLevelHasAGuaranteedBoost()
	{
		Fixtures.bundled().stream().flatMap(region -> region.getTasks().stream()).forEach(task ->
			BoostGuide.levels(task.getRequirements(), Fixtures.account(1, QuestState.FINISHED)).forEach(level ->
			{
				AccountSnapshot account = Fixtures.account(level.getLevel() - 1, QuestState.FINISHED);
				assertTrue(task.getId() + " " + level.describe(), BoostGuide.options(level, account).stream()
					.anyMatch(option -> option.isEnough() && (!option.isRandom()
						|| level.getSkill() == Skill.CONSTRUCTION && !level.isHouse())));
			}));
	}

	/** The best guaranteed boost at level 80, from the OSRS Wiki's tables. */
	@Test
	public void largestGuaranteedBoosts()
	{
		Map<Skill, Integer> expected = new EnumMap<>(Skill.class);
		expected.put(Skill.AGILITY, 5);
		expected.put(Skill.COOKING, 6);
		expected.put(Skill.CRAFTING, 4);
		expected.put(Skill.FARMING, 3);
		expected.put(Skill.FIREMAKING, 1);
		expected.put(Skill.FISHING, 6);
		expected.put(Skill.FLETCHING, 4);
		expected.put(Skill.HERBLORE, 4);
		expected.put(Skill.HITPOINTS, 16);
		expected.put(Skill.HUNTER, 6);
		expected.put(Skill.MAGIC, 12);
		expected.put(Skill.MINING, 3);
		expected.put(Skill.RANGED, 12);
		expected.put(Skill.RUNECRAFT, 1);
		expected.put(Skill.SLAYER, 5);
		expected.put(Skill.SMITHING, 4);
		expected.put(Skill.STRENGTH, 17);
		expected.put(Skill.THIEVING, 3);
		expected.put(Skill.WOODCUTTING, 3);
		expected.forEach((skill, most) -> assertEquals(skill.getName(), most.intValue(), Arrays.stream(Boost.values())
			.filter(boost -> !boost.isRandom() && boost.getSkills().contains(skill))
			.mapToInt(boost -> boost.amount(skill, 80)).max().getAsInt()));
	}

	@Test
	public void stewNeedsEnoughOfTheRightSpiceAndEvilDave()
	{
		Requirements.SkillLevel runecraft = level(Skill.RUNECRAFT, 54);
		BoostGuide.Option stew = BoostGuide.options(runecraft, LEVEL_50).get(0);
		assertEquals(List.of(new ItemNeed(DiaryItem.PLAIN_STEW, 1, false, ""),
			new ItemNeed(DiaryItem.ORANGE_SPICE, 3, false, "")), stew.getItems());
		assertEquals(5, stew.getAmount());
		assertTrue(stew.isRandom());
		assertFalse(stew.isAvailable());

		AccountSnapshot stocked = with(with(LEVEL_50, DiaryItem.PLAIN_STEW, 1), DiaryItem.ORANGE_SPICE, 3);
		assertTrue(BoostGuide.options(runecraft, stocked).get(0).isAvailable());
		assertFalse(BoostGuide.options(runecraft, with(stocked, DiaryItem.ORANGE_SPICE, 2)).get(0).isAvailable());

		AccountSnapshot noQuest = with(with(Fixtures.account(50, QuestState.NOT_STARTED), DiaryItem.PLAIN_STEW, 1),
			DiaryItem.ORANGE_SPICE, 3);
		BoostGuide.Option locked = BoostGuide.options(runecraft, noQuest).get(0);
		assertFalse(locked.isAvailable());
		assertFalse(locked.getNote().isEmpty());
	}

	@Test
	public void fewestDosesForEachBoost()
	{
		int[] expected = {1, 2, 2, 3, 3};
		for (int boost = 1; boost <= 5; boost++)
		{
			assertEquals(expected[boost - 1], BoostGuide.doses(boost));
		}
	}

	@Test
	public void everySkillAStewBoostsHasASpice()
	{
		Boost.SPICY_STEW.getSkills().forEach(skill -> assertNotNull(skill.getName(), BoostGuide.spice(skill)));
	}

	/** Shakers of 4, 3, 2 and 1 doses are listed that many times. */
	@Test
	public void shakersCountByDose()
	{
		for (DiaryItem spice : List.of(DiaryItem.RED_SPICE, DiaryItem.ORANGE_SPICE, DiaryItem.YELLOW_SPICE,
			DiaryItem.BROWN_SPICE))
		{
			assertEquals(10, spice.getItemIds().length);
		}
	}

	@Test
	public void crystalSawAddsToOthersOnlyForBuilding()
	{
		Requirements.SkillLevel build = new Requirements.SkillLevel(Skill.CONSTRUCTION, 56, true, true, true);
		assertEquals(List.of("Cup of tea (trimmed, own house) + Crystal saw", "Spicy stew (random) + Crystal saw"),
			names(BoostGuide.options(build, LEVEL_50)));
		assertEquals(List.of("Spicy stew (random)"), names(BoostGuide.options(level(Skill.CONSTRUCTION, 53), LEVEL_50)));
	}

	@Test
	public void onlyUnmetBoostableLevelsAreListed()
	{
		Requirement met = new Requirements.Any(List.of(level(Skill.MAGIC, 50), level(Skill.RANGED, 55)));
		Requirement open = new Requirements.Any(List.of(level(Skill.MAGIC, 52), level(Skill.RANGED, 53)));
		assertEquals(List.of(level(Skill.MAGIC, 52), level(Skill.RANGED, 53)), List.copyOf(
			BoostGuide.levels(List.of(met, open, Fixtures.unboostable(Skill.FARMING, 51)), LEVEL_50)));
	}

	/** 100 earth runes: 78 Runecraft, or 52 with two Raiments pieces or one and a lit lantern. */
	@Test
	public void raimentsReplaceOrCombineWithABoost()
	{
		DiaryTask earth = Fixtures.bundled().stream().flatMap(region -> region.getTasks().stream())
			.filter(task -> task.getId().equals("varrock_elite_05")).findFirst().get();
		AccountSnapshot oneGear = with(LEVEL_50, DiaryItem.EYE_HAT, 1);
		AccountSnapshot twoGear = with(oneGear, DiaryItem.EYE_BOOTS, 1);
		BoostPool stew = new BoostPool(List.of(Boost.SPICY_STEW));

		assertEquals(Outcome.UNMET, Requirements.all(earth.getRequirements(), twoGear, BoostPool.none()).getOutcome());
		assertEquals(Outcome.BOOST, Requirements.all(earth.getRequirements(), twoGear, stew).getOutcome());
		assertEquals(Outcome.UNKNOWN, Requirements.all(earth.getRequirements(), oneGear, stew).getOutcome());
		assertEquals(Outcome.BOOST, Requirements.all(earth.getRequirements(),
			with(oneGear, DiaryItem.LANTERN_MAGIC, 1), stew).getOutcome());
		assertEquals(Outcome.MET, Requirements.all(earth.getRequirements(),
			twoGear.toBuilder().level(Skill.RUNECRAFT, 52).build(), BoostPool.none()).getOutcome());
	}
}
