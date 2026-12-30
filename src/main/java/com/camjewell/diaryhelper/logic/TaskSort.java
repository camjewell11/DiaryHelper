package com.camjewell.diaryhelper.logic;

import java.util.Comparator;
import java.util.function.ToIntFunction;
import lombok.Getter;

/**
 * Ties keep the order of the diaries, because sorting is stable.
 */
public enum TaskSort
{
	REGION("Region and tier", null),
	HIGHEST_LEVEL("Highest level needed", task -> TaskFacts.highestLevel(task.getTask())),
	LEVELS_MISSING("Total levels missing", task -> task.getEvaluation() == null ? Integer.MAX_VALUE
		: task.getEvaluation().getLevelsMissing()),
	REQUIREMENTS_MISSING("Requirements missing", task -> task.getEvaluation() == null ? Integer.MAX_VALUE
		: task.getEvaluation().getProblems().size()),
	STEPS("Number of steps", task -> task.getTask().getSteps().size());

	@Getter
	private final String displayName;
	private final ToIntFunction<DiaryView.TaskView> value;

	TaskSort(String displayName, ToIntFunction<DiaryView.TaskView> value)
	{
		this.displayName = displayName;
		this.value = value;
	}

	/** Lowest first, or null to keep the order of the diaries. */
	Comparator<DiaryView.TaskView> comparator()
	{
		return value == null ? null : Comparator.comparingInt(value);
	}

	@Override
	public String toString()
	{
		return displayName;
	}
}
