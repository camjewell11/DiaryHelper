package com.camjewell.diaryhelper.logic;

import com.camjewell.diaryhelper.data.DiaryTask;
import java.util.ArrayList;
import java.util.List;
import net.runelite.api.Skill;

/**
 * Answers questions about a task's requirements, including those inside groups.
 */
public final class TaskFacts
{
	private TaskFacts()
	{
	}

	/** Every requirement of this kind, including the ones in "any of" groups. */
	public static <T extends Requirement> List<T> find(DiaryTask task, Class<T> kind)
	{
		List<T> found = new ArrayList<>();
		collect(task.getRequirements(), kind, found);
		return found;
	}

	private static <T extends Requirement> void collect(List<Requirement> requirements, Class<T> kind, List<T> found)
	{
		for (Requirement requirement : requirements)
		{
			if (kind.isInstance(requirement))
			{
				found.add(kind.cast(requirement));
			}
			collect(requirement.children(), kind, found);
		}
	}

	/** The highest skill level the task needs, or 0. Of alternatives, the lowest one counts. */
	public static int highestLevel(DiaryTask task)
	{
		return highestLevel(task.getRequirements());
	}

	private static int highestLevel(List<Requirement> requirements)
	{
		int highest = 0;
		for (Requirement requirement : requirements)
		{
			int level;
			if (requirement instanceof Requirements.SkillLevel)
			{
				level = ((Requirements.SkillLevel) requirement).getLevel();
			}
			else if (requirement instanceof Requirements.AnySkill)
			{
				level = ((Requirements.AnySkill) requirement).getLevel();
			}
			else if (requirement instanceof Requirements.Any)
			{
				level = requirement.children().stream().mapToInt(child -> highestLevel(List.of(child))).min().orElse(0);
			}
			else
			{
				level = highestLevel(requirement.children());
			}
			highest = Math.max(highest, level);
		}
		return highest;
	}

	/** Whether the task asks for this skill at a level in the range. */
	static boolean usesSkill(DiaryTask task, Skill skill, int min, int max)
	{
		return find(task, Requirements.SkillLevel.class).stream()
			.anyMatch(level -> level.getSkill() == skill && level.getLevel() >= min && level.getLevel() <= max);
	}
}
