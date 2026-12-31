package com.camjewell.diaryhelper.logic;

import java.util.Arrays;
import java.util.stream.Collectors;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Which boosts count towards a task's status. The names are saved in the config.
 */
@Getter
@RequiredArgsConstructor
public enum BoostChoice
{
	EVERY("Every boost", BoostPool.ALL),
	RELIABLE("No random boosts", new BoostPool(Arrays.stream(Boost.values()).filter(boost -> !boost.isRandom())
		.collect(Collectors.toList()))),
	NONE("No boosts", BoostPool.none());

	private final String displayName;
	private final BoostPool pool;

	/** Shown in the config list. */
	@Override
	public String toString()
	{
		return displayName;
	}
}
