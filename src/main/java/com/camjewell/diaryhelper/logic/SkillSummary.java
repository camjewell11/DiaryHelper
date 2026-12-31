package com.camjewell.diaryhelper.logic;

import com.camjewell.diaryhelper.data.DiaryRegion;
import com.camjewell.diaryhelper.data.DiaryTask;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeMap;
import lombok.Value;
import net.runelite.api.Skill;

/**
 * For each skill, the next levels that open diary tasks need, and which tasks those are.
 */
public final class SkillSummary
{
	private SkillSummary()
	{
	}

	@Value
	public static class SkillGoals
	{
		Skill skill;
		int level;
		List<Goal> goals;
	}

	@Value
	public static class Goal
	{
		int level;
		/** Tasks that need nothing else come first. */
		List<GoalTask> tasks;
	}

	@Value
	public static class GoalTask
	{
		DiaryRegion region;
		DiaryTask task;
		/** What is still in the way at this level, without boosts. */
		List<Evaluation.Problem> alsoNeeds;
	}

	/** Skills with no higher level to reach are left out. */
	public static List<SkillGoals> of(DiaryView view, int goalsPerSkill)
	{
		AccountSnapshot account = view.getAccount();
		List<SkillGoals> result = new ArrayList<>();
		if (account == null)
		{
			return result;
		}
		for (Skill skill : Skill.values())
		{
			Integer level = account.getLevels().get(skill);
			if (level == null)
			{
				continue;
			}
			List<Goal> goals = new ArrayList<>();
			tasksByLevel(view, account, skill, level).forEach((next, tasks) ->
			{
				if (goals.size() < goalsPerSkill)
				{
					tasks.sort(Comparator.comparing(task -> !task.getAlsoNeeds().isEmpty()));
					goals.add(new Goal(next, tasks));
				}
			});
			if (!goals.isEmpty())
			{
				result.add(new SkillGoals(skill, level, goals));
			}
		}
		return result;
	}

	private static TreeMap<Integer, List<GoalTask>> tasksByLevel(DiaryView view, AccountSnapshot account, Skill skill,
		int level)
	{
		TreeMap<Integer, List<GoalTask>> levels = new TreeMap<>();
		for (DiaryView.RegionView region : view.getRegions())
		{
			for (DiaryView.TaskView open : region.getTasks())
			{
				if (open.getStatus() == null || open.getStatus() == TaskStatus.COMPLETED)
				{
					continue;
				}
				DiaryTask task = open.getTask();
				List<Evaluation.Problem> now = problems(task, account);
				TaskFacts.find(task, Requirements.SkillLevel.class).stream()
					.filter(need -> need.getSkill() == skill && need.getLevel() > level)
					.mapToInt(Requirements.SkillLevel::getLevel)
					.distinct()
					.forEach(next ->
					{
						List<Evaluation.Problem> then = problems(task, account.toBuilder().level(skill, next).build());
						// The same when the player already has an alternative to this skill
						if (!then.equals(now))
						{
							levels.computeIfAbsent(next, key -> new ArrayList<>())
								.add(new GoalTask(region.getRegion(), task, then));
						}
					});
			}
		}
		return levels;
	}

	private static List<Evaluation.Problem> problems(DiaryTask task, AccountSnapshot account)
	{
		return Requirements.all(task.getRequirements(), account, BoostPool.none()).getProblems();
	}
}
