package com.camjewell.diaryhelper.logic;

import com.camjewell.diaryhelper.data.DiaryTask;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.stream.Collectors;
import lombok.Value;
import net.runelite.api.Skill;

/**
 * For each skill, the next levels that open up diary tasks.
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
		/** Open tasks that ask for exactly this level. */
		int tasks;
		/** Of those, the ones that need nothing else after this level. */
		int ready;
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
		List<DiaryTask> open = view.getRegions().stream()
			.flatMap(region -> region.getTasks().stream())
			.filter(task -> task.getStatus() != null && task.getStatus() != TaskStatus.COMPLETED)
			.map(DiaryView.TaskView::getTask)
			.collect(Collectors.toList());

		for (Skill skill : Skill.values())
		{
			Integer level = account.getLevels().get(skill);
			if (level == null)
			{
				continue;
			}
			List<DiaryTask> using = open.stream()
				.filter(task -> TaskFacts.usesSkill(task, skill, level + 1))
				.collect(Collectors.toList());
			TreeSet<Integer> levels = new TreeSet<>();
			using.forEach(task -> TaskFacts.find(task, Requirements.SkillLevel.class).stream()
				.filter(need -> need.getSkill() == skill && need.getLevel() > level)
				.forEach(need -> levels.add(need.getLevel())));

			List<Goal> goals = new ArrayList<>();
			long readyBefore = ready(using, account);
			for (int next : levels)
			{
				if (goals.size() == goalsPerSkill)
				{
					break;
				}
				long ready = ready(using, account.toBuilder().level(skill, next).build());
				int tasks = (int) using.stream()
					.filter(task -> TaskFacts.find(task, Requirements.SkillLevel.class).stream()
						.anyMatch(need -> need.getSkill() == skill && need.getLevel() == next))
					.count();
				goals.add(new Goal(next, tasks, (int) (ready - readyBefore)));
				readyBefore = ready;
			}
			if (!goals.isEmpty())
			{
				result.add(new SkillGoals(skill, level, goals));
			}
		}
		return result;
	}

	private static long ready(List<DiaryTask> tasks, AccountSnapshot account)
	{
		return tasks.stream()
			.filter(task -> Requirements.all(task.getRequirements(), account, BoostPool.none()).getOutcome() == Outcome.MET)
			.count();
	}
}
