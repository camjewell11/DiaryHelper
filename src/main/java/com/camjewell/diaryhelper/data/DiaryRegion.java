package com.camjewell.diaryhelper.data;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.ToIntFunction;
import lombok.Value;

@Value
public class DiaryRegion
{
	String id;
	String name;
	String journalTitle;
	String wiki;
	List<DiaryTask> tasks;

	/** The ids of the completed tasks, going by the game's variables. */
	public Set<String> completed(ToIntFunction<DiaryVar> values)
	{
		Set<String> completed = new HashSet<>();
		for (DiaryTask task : tasks)
		{
			if (task.getCompletion().isDone(values.applyAsInt(task.getCompletion().getVar())))
			{
				completed.add(task.getId());
			}
		}
		for (DiaryTask task : tasks)
		{
			DiaryVar tierCount = task.getCompletion().getTierCount();
			if (tierCount == null || completed.contains(task.getId()))
			{
				continue;
			}
			long found = tasks.stream()
				.filter(other -> other.getTier() == task.getTier() && completed.contains(other.getId()))
				.count();
			// The game counts one more than the other tasks explain, so it has to be this one
			if (values.applyAsInt(tierCount) > found)
			{
				completed.add(task.getId());
			}
		}
		return completed;
	}
}
