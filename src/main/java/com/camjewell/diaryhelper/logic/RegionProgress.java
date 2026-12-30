package com.camjewell.diaryhelper.logic;

import java.util.Set;
import lombok.Value;

/**
 * Completed tasks of one region, as of the last sync.
 */
@Value
public class RegionProgress
{
	Set<String> completed;
	long syncedAt;
}
