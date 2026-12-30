package com.camjewell.diaryhelper.ui;

import com.camjewell.diaryhelper.logic.TaskQuery;
import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.UnaryOperator;

/**
 * Remembers the open tab and region, which sections are expanded, and the search, filters and sort.
 */
public class PanelState
{
	private static final String TAB_KEY = "panelTab";
	private static final String REGION_KEY = "panelRegion";
	private static final String EXPANDED_KEY = "panelExpanded";
	private static final String QUERY_KEY = "panelQuery";

	enum Tab
	{
		DIARIES,
		TASKS,
		SKILLS
	}

	private final BiConsumer<String, String> save;
	private final Gson gson;
	private final Set<String> expanded = new LinkedHashSet<>();
	private final TaskQuery query;
	private Tab tab = Tab.DIARIES;
	private String regionId;

	public PanelState(UnaryOperator<String> load, BiConsumer<String, String> save, Gson gson)
	{
		this.save = save;
		this.gson = gson;
		String region = load.apply(REGION_KEY);
		regionId = region == null ? "" : region;
		String savedTab = load.apply(TAB_KEY);
		for (Tab candidate : Tab.values())
		{
			if (candidate.name().equals(savedTab))
			{
				tab = candidate;
			}
		}
		String saved = load.apply(EXPANDED_KEY);
		if (saved != null && !saved.isEmpty())
		{
			expanded.addAll(Arrays.asList(saved.split(",")));
		}
		query = loadQuery(load.apply(QUERY_KEY));
	}

	private TaskQuery loadQuery(String json)
	{
		try
		{
			TaskQuery saved = json == null ? null : gson.fromJson(json, TaskQuery.class);
			return saved == null ? new TaskQuery() : saved.repaired();
		}
		catch (JsonSyntaxException e)
		{
			return new TaskQuery();
		}
	}

	Tab getTab()
	{
		return tab;
	}

	void setTab(Tab tab)
	{
		this.tab = tab;
		save.accept(TAB_KEY, tab.name());
	}

	/** Empty for the overview. */
	String getRegionId()
	{
		return regionId;
	}

	void setRegionId(String regionId)
	{
		this.regionId = regionId;
		save.accept(REGION_KEY, regionId);
	}

	/** Call {@link #saveQuery()} after changing it. */
	TaskQuery getQuery()
	{
		return query;
	}

	void saveQuery()
	{
		save.accept(QUERY_KEY, gson.toJson(query));
	}

	boolean isExpanded(String section)
	{
		return expanded.contains(section);
	}

	void toggle(String section)
	{
		if (!expanded.remove(section))
		{
			expanded.add(section);
		}
		save.accept(EXPANDED_KEY, String.join(",", expanded));
	}
}
