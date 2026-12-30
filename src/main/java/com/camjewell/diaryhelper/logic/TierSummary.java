package com.camjewell.diaryhelper.logic;

import com.camjewell.diaryhelper.data.DiaryTask;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Merges the requirements of several tasks into the least that covers all of them.
 */
public final class TierSummary
{
	private TierSummary()
	{
	}

	public static List<Requirement> combine(Collection<DiaryTask> tasks)
	{
		Map<Object, Requirement> merged = new LinkedHashMap<>();
		for (DiaryTask task : tasks)
		{
			for (Requirement requirement : task.getRequirements())
			{
				merged.merge(key(requirement), requirement, (a, b) -> strength(b) > strength(a) ? b : a);
			}
		}

		List<Requirement> result = new ArrayList<>(merged.values());
		// An unboostable level also covers a boostable one of the same skill that is no higher
		result.removeIf(requirement -> requirement instanceof Requirements.SkillLevel
			&& result.stream().anyMatch(other -> covers(other, (Requirements.SkillLevel) requirement)));
		result.sort((a, b) -> Integer.compare(order(a), order(b)));
		return result;
	}

	private static boolean covers(Requirement other, Requirements.SkillLevel level)
	{
		if (!(other instanceof Requirements.SkillLevel) || !level.isBoostable())
		{
			return false;
		}
		Requirements.SkillLevel hard = (Requirements.SkillLevel) other;
		return !hard.isBoostable() && hard.getSkill() == level.getSkill() && hard.getLevel() >= level.getLevel();
	}

	private static Object key(Requirement requirement)
	{
		if (requirement instanceof Requirements.SkillLevel)
		{
			Requirements.SkillLevel level = (Requirements.SkillLevel) requirement;
			return List.of(level.getSkill(), level.isBoostable());
		}
		if (requirement instanceof Requirements.QuestProgress)
		{
			return ((Requirements.QuestProgress) requirement).getQuest();
		}
		if (requirement instanceof Requirements.VarAtLeast)
		{
			return ((Requirements.VarAtLeast) requirement).getVar();
		}
		if (requirement instanceof Requirements.QuestPoints || requirement instanceof Requirements.CombatLevel)
		{
			return requirement.getClass();
		}
		return requirement;
	}

	private static int strength(Requirement requirement)
	{
		if (requirement instanceof Requirements.SkillLevel)
		{
			return ((Requirements.SkillLevel) requirement).getLevel();
		}
		if (requirement instanceof Requirements.QuestProgress)
		{
			return ((Requirements.QuestProgress) requirement).getStage().ordinal();
		}
		if (requirement instanceof Requirements.VarAtLeast)
		{
			return ((Requirements.VarAtLeast) requirement).getMin();
		}
		if (requirement instanceof Requirements.QuestPoints)
		{
			return ((Requirements.QuestPoints) requirement).getPoints();
		}
		if (requirement instanceof Requirements.CombatLevel)
		{
			return ((Requirements.CombatLevel) requirement).getLevel();
		}
		return 0;
	}

	/** Skills first, then quests, then the rest. */
	private static int order(Requirement requirement)
	{
		return requirement instanceof Requirements.SkillLevel ? 0
			: requirement instanceof Requirements.QuestProgress ? 1 : 2;
	}
}
