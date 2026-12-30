package com.camjewell.diaryhelper;

import com.camjewell.diaryhelper.logic.Boost;
import java.util.Collections;
import java.util.Set;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(DiaryHelperConfig.GROUP)
public interface DiaryHelperConfig extends Config
{
	String GROUP = "diaryhelper";
	String BOOSTS_KEY = "availableBoosts";

	@ConfigItem(
		keyName = BOOSTS_KEY,
		name = "Available boosts",
		description = "Boosts you have or can get. Ctrl-click to choose several.<br>"
			+ "Only these are used for \"Can do with a boost\"."
	)
	default Set<Boost> availableBoosts()
	{
		return Collections.emptySet();
	}
}
