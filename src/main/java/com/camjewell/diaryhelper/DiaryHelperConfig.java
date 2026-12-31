package com.camjewell.diaryhelper;

import com.camjewell.diaryhelper.logic.BoostChoice;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(DiaryHelperConfig.GROUP)
public interface DiaryHelperConfig extends Config
{
	String GROUP = "diaryhelper";
	String BOOSTS_KEY = "countedBoosts";

	@ConfigItem(
		keyName = BOOSTS_KEY,
		name = "Boosts to count",
		description = "Which boosts count for \"Can do with a boost\".<br>"
			+ "Random boosts, such as spicy stews, can take several tries."
	)
	default BoostChoice countedBoosts()
	{
		return BoostChoice.EVERY;
	}
}
