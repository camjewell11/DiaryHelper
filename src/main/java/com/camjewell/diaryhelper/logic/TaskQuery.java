package com.camjewell.diaryhelper.logic;

import com.camjewell.diaryhelper.data.DiaryRegion;
import com.camjewell.diaryhelper.data.DiaryTask;
import com.camjewell.diaryhelper.data.Tier;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import lombok.Data;
import net.runelite.api.Skill;

/**
 * The search text, filters and sort. Filters combine, and one that isn't set lets everything through.
 */
@Data
public class TaskQuery
{
	private String search = "";
	/** A region id, or empty for all of them. */
	private String region = "";
	private Tier tier;
	private TaskStatus status;
	private Skill skill;
	private boolean hideCompleted = true;
	private TaskSort sort = TaskSort.REGION;

	@lombok.Value
	public static class Match
	{
		DiaryRegion region;
		DiaryView.TaskView task;
	}

	public List<Match> run(DiaryView view)
	{
		String[] words = search.toLowerCase(Locale.ROOT).trim().split("\\s+");
		List<Match> matches = new ArrayList<>();
		for (DiaryView.RegionView region : view.getRegions())
		{
			if (!this.region.isEmpty() && !this.region.equals(region.getRegion().getId()))
			{
				continue;
			}
			for (DiaryView.TaskView task : region.getTasks())
			{
				if (accepts(task) && contains(region.getRegion(), task.getTask(), words))
				{
					matches.add(new Match(region.getRegion(), task));
				}
			}
		}
		if (sort.comparator() != null)
		{
			matches.sort((a, b) -> sort.comparator().compare(a.getTask(), b.getTask()));
		}
		return matches;
	}

	private boolean accepts(DiaryView.TaskView view)
	{
		DiaryTask task = view.getTask();
		return (tier == null || task.getTier() == tier)
			&& (status == null || view.getStatus() == status)
			// Asking for completed tasks wins over hiding them
			&& (!hideCompleted || status == TaskStatus.COMPLETED || view.getStatus() != TaskStatus.COMPLETED)
			&& (skill == null || TaskFacts.usesSkill(task, skill, 0));
	}

	/** Every word has to be somewhere in the task, its region, or the skills, quests and items it needs. */
	private static boolean contains(DiaryRegion region, DiaryTask task, String[] words)
	{
		if (words.length == 1 && words[0].isEmpty())
		{
			return true;
		}
		String text = (task.getText() + "\n" + region.getName() + "\n" + task.getTier().getDisplayName() + "\n"
			+ task.getLocation() + "\n"
			+ TaskFacts.find(task, Requirement.class).stream().map(Requirement::describe)
				.collect(Collectors.joining("\n")) + "\n"
			+ task.getItems().stream().map(item -> item.getItem().getDisplayName()).collect(Collectors.joining("\n")))
			.toLowerCase(Locale.ROOT);
		for (String word : words)
		{
			if (!text.contains(word))
			{
				return false;
			}
		}
		return true;
	}

	/** How many filters are on, not counting the search text or the sort. */
	public int activeFilters()
	{
		int count = 0;
		count += region.isEmpty() ? 0 : 1;
		count += tier == null ? 0 : 1;
		count += status == null ? 0 : 1;
		count += skill == null ? 0 : 1;
		count += hideCompleted ? 1 : 0;
		return count;
	}

	/** Replaces anything missing from an older or damaged save. */
	public TaskQuery repaired()
	{
		search = search == null ? "" : search;
		region = region == null ? "" : region;
		sort = sort == null ? TaskSort.REGION : sort;
		return this;
	}
}
