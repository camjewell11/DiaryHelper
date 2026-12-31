package com.camjewell.diaryhelper.logic;

import com.camjewell.diaryhelper.data.DiaryRegion;
import com.camjewell.diaryhelper.data.DiaryTask;
import com.camjewell.diaryhelper.data.Tier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import lombok.Value;

/**
 * Everything the panel shows, worked out up front so drawing it needs no client access.
 */
@Value
public class DiaryView
{
	boolean loggedIn;
	/** Null until the account has been read once. */
	@Nullable
	AccountSnapshot account;
	List<RegionView> regions;

	@Value
	public static class RegionView
	{
		DiaryRegion region;
		/** Null when the region has never been synced on this account. */
		@Nullable
		Long syncedAt;
		List<TaskView> tasks;

		public List<TaskView> tier(Tier tier)
		{
			return tasks.stream().filter(task -> task.getTask().getTier() == tier).collect(Collectors.toList());
		}

		public boolean isSynced()
		{
			return syncedAt != null;
		}
	}

	@Value
	public static class TaskView
	{
		DiaryTask task;
		/** Null when the region isn't synced or the account hasn't been read. */
		@Nullable
		TaskStatus status;
		/** Null when the account hasn't been read. */
		@Nullable
		Evaluation evaluation;
	}

	/** Whether nothing but item counts changed. */
	public boolean sameApartFromItems(DiaryView other)
	{
		return loggedIn == other.loggedIn && regions.equals(other.regions)
			&& account != null && other.account != null
			&& account.toBuilder().clearItems().build().equals(other.account.toBuilder().clearItems().build());
	}

	/** Keeps whether each region is synced, but not when. */
	public DiaryView withoutSyncTimes()
	{
		return new DiaryView(loggedIn, account, regions.stream()
			.map(region -> new RegionView(region.getRegion(), region.isSynced() ? 0L : null, region.getTasks()))
			.collect(Collectors.toList()));
	}

	public static DiaryView create(List<DiaryRegion> regions, @Nullable AccountSnapshot account,
		Map<String, RegionProgress> progress, BoostPool boosts, boolean loggedIn)
	{
		List<RegionView> views = new ArrayList<>();
		for (DiaryRegion region : regions)
		{
			RegionProgress synced = progress.get(region.getId());
			List<TaskView> tasks = new ArrayList<>();
			for (DiaryTask task : region.getTasks())
			{
				Evaluation evaluation = account == null ? null
					: Requirements.all(task.getRequirements(), account, boosts);
				tasks.add(new TaskView(task, status(task, synced, evaluation), evaluation));
			}
			views.add(new RegionView(region, synced == null ? null : synced.getSyncedAt(),
				Collections.unmodifiableList(tasks)));
		}
		return new DiaryView(loggedIn, account, Collections.unmodifiableList(views));
	}

	private static TaskStatus status(DiaryTask task, RegionProgress synced, Evaluation evaluation)
	{
		if (synced == null)
		{
			return null;
		}
		if (synced.getCompleted().contains(task.getId()))
		{
			return TaskStatus.COMPLETED;
		}
		return evaluation == null ? null : TaskStatus.of(evaluation.getOutcome());
	}

	public static long count(List<TaskView> tasks, TaskStatus status)
	{
		return tasks.stream().filter(task -> task.getStatus() == status).count();
	}
}
