package com.camjewell.diaryhelper.logic;

import com.camjewell.diaryhelper.Fixtures;
import com.camjewell.diaryhelper.data.DiaryItem;
import com.camjewell.diaryhelper.data.DiaryTask;
import com.camjewell.diaryhelper.data.DiaryVar;
import com.camjewell.diaryhelper.data.Tier;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class RequirementsTest
{
	private static final AccountSnapshot LEVEL_50 = Fixtures.account(50, QuestState.NOT_STARTED);

	private static BoostPool pool(Boost... boosts)
	{
		return new BoostPool(List.of(boosts));
	}

	private static void check(Requirement requirement, AccountSnapshot account, BoostPool boosts, Outcome outcome,
		String... problems)
	{
		Evaluation evaluation = requirement.evaluate(account, boosts);
		assertEquals(outcome, evaluation.getOutcome());
		assertEquals(List.of(problems),
			evaluation.getProblems().stream().map(Evaluation.Problem::getText).collect(Collectors.toList()));
	}

	private static TaskStatus status(AccountSnapshot account, BoostPool boosts, Set<String> done, DiaryTask task)
	{
		return Fixtures.view(account, boosts, done, List.of(Fixtures.region("r", "R", task)))
			.getRegions().get(0).getTasks().get(0).getStatus();
	}

	@Test
	public void statuses()
	{
		DiaryTask task = Fixtures.task("a", Tier.EASY, "A", 1, Fixtures.skill(Skill.CRAFTING, 53));
		assertEquals(TaskStatus.MISSING, status(LEVEL_50, BoostPool.none(), Set.of(), task));
		assertEquals(TaskStatus.CAN_BOOST, status(LEVEL_50, pool(Boost.MUSHROOM_PIE), Set.of(), task));
		assertEquals(TaskStatus.CAN_DO,
			status(Fixtures.account(53, QuestState.NOT_STARTED), BoostPool.none(), Set.of(), task));
		assertEquals(TaskStatus.COMPLETED, status(LEVEL_50, BoostPool.none(), Set.of("a"), task));
		assertEquals(TaskStatus.NEEDS_CHECKING, status(LEVEL_50, BoostPool.none(), Set.of(),
			Fixtures.task("b", Tier.EASY, "B", 1, new Requirements.ManualCheck("rank"))));
		// Something definitely missing outweighs something unknown
		assertEquals(TaskStatus.MISSING, status(LEVEL_50, BoostPool.none(), Set.of(), Fixtures.task("c", Tier.EASY, "C",
			1, new Requirements.ManualCheck("rank"), Fixtures.skill(Skill.CRAFTING, 53))));
	}

	/** +3 Thieving has a guaranteed boost; +4 takes a spicy stew. */
	@Test
	public void settingDecidesWhichBoostsCount()
	{
		DiaryTask three = Fixtures.task("a", Tier.EASY, "A", 1, Fixtures.skill(Skill.THIEVING, 53));
		DiaryTask four = Fixtures.task("b", Tier.EASY, "B", 1, Fixtures.skill(Skill.THIEVING, 54));
		assertEquals(TaskStatus.CAN_BOOST, status(LEVEL_50, BoostChoice.EVERY.getPool(), Set.of(), three));
		assertEquals(TaskStatus.CAN_BOOST, status(LEVEL_50, BoostChoice.EVERY.getPool(), Set.of(), four));
		assertEquals(TaskStatus.CAN_BOOST, status(LEVEL_50, BoostChoice.RELIABLE.getPool(), Set.of(), three));
		assertEquals(TaskStatus.MISSING, status(LEVEL_50, BoostChoice.RELIABLE.getPool(), Set.of(), four));
		assertEquals(TaskStatus.MISSING, status(LEVEL_50, BoostChoice.NONE.getPool(), Set.of(), three));
	}

	/** 85 to 90 Smithing takes a spicy stew, whether or not the player selected it. */
	@Test
	public void marksLevelsThatAnyBoostCouldReach()
	{
		AccountSnapshot account = LEVEL_50.toBuilder().level(Skill.SMITHING, 85).build();
		Requirement near = Fixtures.skill(Skill.SMITHING, 90);
		Requirement far = Fixtures.skill(Skill.SMITHING, 91);
		Requirement fixed = Fixtures.unboostable(Skill.SMITHING, 90);
		Evaluation all = Requirements.all(List.of(near, far, fixed), account, BoostPool.none());
		assertEquals(Outcome.UNMET, all.getOutcome());
		assertEquals(List.of(Outcome.BOOST, Outcome.UNMET, Outcome.UNMET),
			all.getProblems().stream().map(Evaluation.Problem::getOutcome).collect(Collectors.toList()));

		Evaluation any = new Requirements.Any(List.of(near, far)).evaluate(account, BoostPool.none());
		assertEquals(Outcome.UNMET, any.getOutcome());
		assertEquals(Outcome.BOOST, any.withEveryBoost());
		assertEquals(Outcome.UNMET, new Requirements.All(List.of(near, far)).evaluate(account, BoostPool.none())
			.withEveryBoost());
	}

	@Test
	public void neverSyncedHasNoStatus()
	{
		DiaryView view = DiaryView.create(List.of(Fixtures.region("r", "R", Fixtures.task("a", Tier.EASY, "A", 1))),
			LEVEL_50, Map.of(), BoostPool.none(), true);
		assertNull(view.getRegions().get(0).getTasks().get(0).getStatus());
	}

	@Test
	public void itemsNeverBlock()
	{
		DiaryTask task = Fixtures.withItem(Fixtures.task("a", Tier.EASY, "A", 1), DiaryItem.values()[0]);
		assertEquals(TaskStatus.CAN_DO, status(LEVEL_50, BoostPool.none(), Set.of(), task));
	}

	@Test
	public void namesTheSmallestBoostThatIsEnough()
	{
		Requirement fishing = Fixtures.skill(Skill.FISHING, 54);
		check(fishing, LEVEL_50, pool(Boost.SUPER_FISHING_POTION, Boost.ADMIRAL_PIE, Boost.FISHING_POTION),
			Outcome.BOOST, "Needs +4 Fishing (Admiral pie)");
		// Two boosts of the same skill don't add up
		check(fishing, LEVEL_50, pool(Boost.FISHING_POTION, Boost.FISH_PIE), Outcome.UNMET, "Fishing 50/54");
	}

	@Test
	public void percentageBoostsUseTheRealLevelRoundedDown()
	{
		assertEquals(3, Boost.CHEFS_DELIGHT.amount(Skill.COOKING, 50));
		assertEquals(5, Boost.CHEFS_DELIGHT.amount(Skill.COOKING, 99));
		assertEquals(4, Boost.WILD_PIE.amount(Skill.RANGED, 50));
		assertEquals(5, Boost.WILD_PIE.amount(Skill.SLAYER, 50));
	}

	@Test
	public void unboostableLevelsIgnoreBoosts()
	{
		check(Fixtures.unboostable(Skill.FARMING, 51), LEVEL_50, pool(Boost.GARDEN_PIE), Outcome.UNMET,
			"Farming 50/51 (can't boost)");
	}

	@Test
	public void randomBoostsAreOnlyAPossibilityAndALastResort()
	{
		Requirement crafting = Fixtures.skill(Skill.CRAFTING, 54);
		check(crafting, LEVEL_50, pool(Boost.SPICY_STEW), Outcome.BOOST,
			"Needs +4 Crafting (Spicy stew (random), possible up to +5)");
		check(crafting, LEVEL_50, pool(Boost.SPICY_STEW, Boost.MUSHROOM_PIE), Outcome.BOOST,
			"Needs +4 Crafting (Mushroom pie)");
	}

	@Test
	public void onlyTheCrystalSawStacks()
	{
		BoostPool boosts = pool(Boost.CUP_OF_TEA_TRIMMED, Boost.CRYSTAL_SAW);
		check(new Requirements.SkillLevel(Skill.CONSTRUCTION, 56, true, true, true), LEVEL_50, boosts, Outcome.BOOST,
			"Needs +6 Construction (Cup of tea (trimmed, own house) + Crystal saw)");
		check(new Requirements.SkillLevel(Skill.CONSTRUCTION, 57, true, true, true), LEVEL_50, boosts, Outcome.UNMET,
			"Construction 50/57");
		// Nothing is sawn, so the saw doesn't help
		check(new Requirements.SkillLevel(Skill.CONSTRUCTION, 56, true, true, false), LEVEL_50, boosts, Outcome.UNMET,
			"Construction 50/56");
		// Tea only works in the player's own house
		check(new Requirements.SkillLevel(Skill.CONSTRUCTION, 53, true, false, false), LEVEL_50, boosts, Outcome.UNMET,
			"Construction 50/53");
	}

	@Test
	public void everyBoostHelpsSomething()
	{
		for (Boost boost : Boost.values())
		{
			assertTrue(boost.name(), !boost.getSkills().isEmpty());
			boost.getSkills().forEach(skill -> assertTrue(boost.name(), boost.amount(skill, 50) > 0));
		}
	}

	@Test
	public void eitherOptionIsEnough()
	{
		Requirement magic = Fixtures.skill(Skill.MAGIC, 60);
		Requirement ranged = Fixtures.skill(Skill.RANGED, 55);
		Requirement either = new Requirements.Any(List.of(magic, ranged));
		check(either, LEVEL_50, BoostPool.none(), Outcome.UNMET, "Magic 50/60 or Ranged 50/55");
		assertEquals(5, either.evaluate(LEVEL_50, BoostPool.none()).getLevelsMissing());
		check(either, LEVEL_50, pool(Boost.RANGING_POTION), Outcome.BOOST, "Needs +5 Ranged (Ranging or bastion potion)");
		check(either, LEVEL_50.toBuilder().level(Skill.MAGIC, 60).build(), BoostPool.none(), Outcome.MET);
	}

	@Test
	public void questStates()
	{
		Quest quest = Quest.PRIEST_IN_PERIL;
		AccountSnapshot started = AccountSnapshot.builder().quest(quest, QuestState.IN_PROGRESS).build();
		AccountSnapshot finished = AccountSnapshot.builder().quest(quest, QuestState.FINISHED).build();
		AccountSnapshot not = AccountSnapshot.builder().quest(quest, QuestState.NOT_STARTED).build();
		String name = quest.getName();

		Requirement full = new Requirements.QuestProgress(quest, Requirements.QuestStage.FINISHED, "");
		check(full, started, BoostPool.none(), Outcome.UNMET, name + " not finished");
		check(full, finished, BoostPool.none(), Outcome.MET);
		check(full, AccountSnapshot.builder().build(), BoostPool.none(), Outcome.UNKNOWN, name + " not read yet");

		Requirement start = new Requirements.QuestProgress(quest, Requirements.QuestStage.STARTED, "");
		check(start, started, BoostPool.none(), Outcome.MET);
		check(start, not, BoostPool.none(), Outcome.UNMET, name + " not started");

		Requirement partial = new Requirements.QuestProgress(quest, Requirements.QuestStage.PARTIAL, "temple");
		check(partial, started, BoostPool.none(), Outcome.UNKNOWN, "Check " + name + " progress (temple)");
		check(partial, not, BoostPool.none(), Outcome.UNMET, name + " not started");
		check(partial, finished, BoostPool.none(), Outcome.MET);
	}

	@Test
	public void chompyKillsComeFromTheBowsMessages()
	{
		String kill = "You scratch a notch on your bow for the chompy bird kill.";
		assertNull(ChompyKills.after(kill, null));
		assertNull(ChompyKills.after("Something else", null));
		assertEquals(Integer.valueOf(1234),
			ChompyKills.after("You've scratched up a total of 1,234 chompy bird kills so far!", null));
		assertEquals(Integer.valueOf(1), ChompyKills.after("You've scratched up a total of 1 chompy bird kill so far!", 9));
		assertEquals(Integer.valueOf(0),
			ChompyKills.after("You've scratched up no kills yet! You've got to complete the quest first!", null));
		assertEquals(Integer.valueOf(1000), ChompyKills.after(kill, 999));

		Requirement birds = new Requirements.ChompyBirds(1000);
		check(birds, LEVEL_50, BoostPool.none(), Outcome.UNKNOWN,
			"Check: 1,000 chompy bird kills (use Check kills on an ogre bow to update this)");
		check(birds, LEVEL_50.toBuilder().chompyKills(999).build(), BoostPool.none(), Outcome.UNMET,
			"Chompy bird kills 999/1,000");
		check(birds, LEVEL_50.toBuilder().chompyKills(1000).build(), BoostPool.none(), Outcome.MET);
	}

	@Test
	public void otherKinds()
	{
		check(new Requirements.SkillTotal(List.of(Skill.ATTACK, Skill.STRENGTH), 130), LEVEL_50, BoostPool.none(),
			Outcome.UNMET, "Attack + Strength 100/130");
		check(new Requirements.AnySkill(99), LEVEL_50, BoostPool.none(), Outcome.UNMET, "Highest skill 50/99");
		check(new Requirements.CombatLevel(100), LEVEL_50, BoostPool.none(), Outcome.UNMET, "Combat level 50/100");
		check(new Requirements.QuestPoints(32), LEVEL_50, BoostPool.none(), Outcome.MET);
		check(new Requirements.VarAtLeast(DiaryVar.KUDOS, 153, "kudos"),
			LEVEL_50.toBuilder().var(DiaryVar.KUDOS, 100).build(), BoostPool.none(), Outcome.UNMET, "kudos 100/153");
		check(new Requirements.AllQuests(), LEVEL_50, BoostPool.none(), Outcome.UNKNOWN, "Quest points not read yet");
		check(new Requirements.AllQuests(), LEVEL_50.toBuilder().var(DiaryVar.QUEST_POINTS_MAX, 50).build(),
			BoostPool.none(), Outcome.MET);
		DiaryItem gear = DiaryItem.values()[0];
		Requirement owned = new Requirements.OwnedGear(List.of(gear), 1, "gear");
		check(owned, LEVEL_50, BoostPool.none(), Outcome.UNKNOWN, "1 gear (found 0)");
		check(owned, LEVEL_50.toBuilder().item(gear, new ItemCount(0, 0, 1)).build(), BoostPool.none(), Outcome.MET);
	}

	@Test
	public void tierSummaryKeepsTheHighestOfEach()
	{
		List<Requirement> combined = TierSummary.combine(List.of(
			Fixtures.task("a", Tier.EASY, "A", 1, Fixtures.skill(Skill.MAGIC, 40), Fixtures.skill(Skill.MINING, 30)),
			Fixtures.task("b", Tier.EASY, "B", 1, Fixtures.skill(Skill.MAGIC, 55),
				Fixtures.unboostable(Skill.MINING, 30))));
		assertEquals(List.of(Fixtures.skill(Skill.MAGIC, 55), Fixtures.unboostable(Skill.MINING, 30)), combined);
	}
}
