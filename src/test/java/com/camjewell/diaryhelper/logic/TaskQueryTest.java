package com.camjewell.diaryhelper.logic;

import com.camjewell.diaryhelper.Fixtures;
import com.camjewell.diaryhelper.data.DiaryItem;
import com.camjewell.diaryhelper.data.DiaryRegion;
import com.camjewell.diaryhelper.data.Tier;
import com.google.gson.Gson;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import static org.junit.Assert.assertEquals;
import net.runelite.http.api.RuneLiteAPI;
import org.junit.Test;

public class TaskQueryTest
{
	private static final DiaryItem ITEM = DiaryItem.values()[0];
	private static final List<DiaryRegion> REGIONS = List.of(
		Fixtures.region("north", "North",
			Fixtures.task("done", Tier.EASY, "Pet a cat", 1),
			Fixtures.task("magic", Tier.HARD, "Cast a spell", 3, Fixtures.skill(Skill.MAGIC, 60)),
			Fixtures.task("quest", Tier.EASY, "Visit the temple", 2,
				new Requirements.QuestProgress(Quest.PRIEST_IN_PERIL, Requirements.QuestStage.FINISHED, ""),
				Fixtures.skill(Skill.PRAYER, 51))),
		Fixtures.region("south", "South",
			Fixtures.withItem(Fixtures.task("item", Tier.EASY, "Carry a thing", 1), ITEM),
			Fixtures.task("either", Tier.HARD, "Shoot", 4, new Requirements.Any(List.of(
				Fixtures.skill(Skill.RANGED, 55), Fixtures.skill(Skill.MAGIC, 70))))));
	private static final DiaryView VIEW = Fixtures.view(Fixtures.account(50, QuestState.NOT_STARTED),
		BoostPool.none(), Set.of("done"), REGIONS);

	private final TaskQuery query = new TaskQuery();

	private void expect(String... ids)
	{
		assertEquals(List.of(ids), query.run(VIEW).stream().map(match -> match.getTask().getTask().getId())
			.collect(Collectors.toList()));
	}

	@Test
	public void hidesCompletedUnlessAskedFor()
	{
		expect("magic", "quest", "item", "either");
		query.setStatus(TaskStatus.COMPLETED);
		expect("done");
		query.setStatus(null);
		query.setHideCompleted(false);
		expect("done", "magic", "quest", "item", "either");
	}

	@Test
	public void searchLooksAtTextRegionSkillQuestAndItem()
	{
		query.setSearch("SPELL");
		expect("magic");
		query.setSearch("south");
		expect("item", "either");
		query.setSearch("magic");
		expect("magic", "either");
		query.setSearch("priest peril");
		expect("quest");
		query.setSearch(ITEM.getDisplayName());
		expect("item");
		query.setSearch("magic south");
		expect("either");
		query.setSearch("nothing like this");
		expect();
	}

	@Test
	public void filtersCombine()
	{
		query.setTier(Tier.HARD);
		expect("magic", "either");
		query.setRegion("south");
		expect("either");
		query.setStatus(TaskStatus.CAN_DO);
		expect();
		query.setTier(null);
		expect("item");
		assertEquals(3, query.activeFilters());
	}

	@Test
	public void filtersByQuestSkillAndLevel()
	{
		query.setQuest(Quest.PRIEST_IN_PERIL);
		expect("quest");
		query.setQuest(null);
		query.setSkill(Skill.MAGIC);
		expect("magic", "either");
		query.setMinLevel(65);
		expect("either");
		// Without a skill, the easiest way to do the task counts
		query.setSkill(null);
		query.setMinLevel(52);
		query.setMaxLevel(58);
		expect("either");
	}

	@Test
	public void sorts()
	{
		query.setSort(TaskSort.HIGHEST_LEVEL);
		expect("item", "quest", "either", "magic");
		query.setSort(TaskSort.LEVELS_MISSING);
		expect("item", "quest", "either", "magic");
		query.setSort(TaskSort.REQUIREMENTS_MISSING);
		expect("item", "magic", "either", "quest");
		query.setSort(TaskSort.STEPS);
		expect("item", "quest", "magic", "either");
	}

	@Test
	public void survivesSavingAndDamagedSaves()
	{
		Gson gson = RuneLiteAPI.GSON;
		query.setSkill(Skill.MAGIC);
		query.setQuest(Quest.PRIEST_IN_PERIL);
		query.setSort(TaskSort.STEPS);
		assertEquals(query, gson.fromJson(gson.toJson(query), TaskQuery.class).repaired());

		TaskQuery damaged = gson.fromJson("{sort:'GONE',search:null,minLevel:80,maxLevel:10}", TaskQuery.class).repaired();
		assertEquals(TaskSort.REGION, damaged.getSort());
		assertEquals("", damaged.getSearch());
		assertEquals(80, damaged.getMaxLevel());
	}

	@Test
	public void skillSummaryCountsTasksAndWhatBecomesPossible()
	{
		List<SkillSummary.SkillGoals> skills = SkillSummary.of(VIEW, 2);
		SkillSummary.SkillGoals magic = skills.stream().filter(goals -> goals.getSkill() == Skill.MAGIC).findFirst().get();
		assertEquals(List.of(new SkillSummary.Goal(60, 1, 1), new SkillSummary.Goal(70, 1, 1)), magic.getGoals());
		// The quest is still missing, so Prayer alone doesn't make its task possible
		SkillSummary.SkillGoals prayer = skills.stream().filter(goals -> goals.getSkill() == Skill.PRAYER).findFirst().get();
		assertEquals(List.of(new SkillSummary.Goal(51, 1, 0)), prayer.getGoals());
	}
}
