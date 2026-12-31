package com.camjewell.diaryhelper.client;

import com.camjewell.diaryhelper.DiaryHelperConfig;
import com.camjewell.diaryhelper.data.DiaryItem;
import com.camjewell.diaryhelper.data.DiaryRegion;
import com.camjewell.diaryhelper.logic.RegionProgress;
import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import com.google.gson.reflect.TypeToken;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.config.ConfigManager;

/**
 * Keeps progress in the RuneLite profile of the current account (and game mode).
 */
@Slf4j
public class ProgressStore
{
	private static final String PROGRESS_PREFIX = "progress.";
	private static final String BANK_KEY = "bank";
	private static final String CHOMPY_KEY = "chompyKills";

	private final ConfigManager configManager;
	private final Gson gson;

	@Inject
	ProgressStore(ConfigManager configManager, Gson gson)
	{
		this.configManager = configManager;
		this.gson = gson;
	}

	public Map<String, RegionProgress> loadProgress(List<DiaryRegion> regions)
	{
		Map<String, RegionProgress> progress = new HashMap<>();
		for (DiaryRegion region : regions)
		{
			String json = read(PROGRESS_PREFIX + region.getId());
			try
			{
				RegionProgress saved = json == null ? null : gson.fromJson(json, RegionProgress.class);
				if (saved != null && saved.getCompleted() != null)
				{
					progress.put(region.getId(), saved);
				}
			}
			catch (JsonSyntaxException e)
			{
				log.debug("Ignoring unreadable progress for {}", region.getId(), e);
			}
		}
		return progress;
	}

	public void saveProgress(String regionId, RegionProgress progress)
	{
		configManager.setRSProfileConfiguration(DiaryHelperConfig.GROUP, PROGRESS_PREFIX + regionId,
			gson.toJson(progress));
	}

	/** Null when the bank has never been seen on this account. */
	public Map<DiaryItem, Integer> loadBank()
	{
		String json = read(BANK_KEY);
		if (json == null)
		{
			return null;
		}
		try
		{
			Map<String, Integer> saved = gson.fromJson(json, new TypeToken<Map<String, Integer>>()
			{
			}.getType());
			Map<DiaryItem, Integer> bank = new EnumMap<>(DiaryItem.class);
			for (DiaryItem item : DiaryItem.values())
			{
				Integer quantity = saved.get(item.name());
				if (quantity != null)
				{
					bank.put(item, quantity);
				}
			}
			return bank;
		}
		catch (JsonSyntaxException e)
		{
			log.debug("Ignoring unreadable bank", e);
			return null;
		}
	}

	public void saveBank(Map<DiaryItem, Integer> bank)
	{
		configManager.setRSProfileConfiguration(DiaryHelperConfig.GROUP, BANK_KEY, gson.toJson(bank));
	}

	/** Null when the total has never been checked on this account. */
	public Integer loadChompyKills()
	{
		return configManager.getRSProfileKey() == null ? null
			: configManager.getRSProfileConfiguration(DiaryHelperConfig.GROUP, CHOMPY_KEY, Integer.class);
	}

	public void saveChompyKills(int kills)
	{
		configManager.setRSProfileConfiguration(DiaryHelperConfig.GROUP, CHOMPY_KEY, kills);
	}

	private String read(String key)
	{
		return configManager.getRSProfileKey() == null ? null
			: configManager.getRSProfileConfiguration(DiaryHelperConfig.GROUP, key);
	}
}
