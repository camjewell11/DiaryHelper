package com.camjewell.diaryhelper.data;

import lombok.Value;

/**
 * How a task's completion is stored: either one bit of a variable, or a counter that has to reach a minimum.
 */
@Value
public class Completion
{
	DiaryVar var;
	/** Bit index, or -1 when {@link #min} is used. */
	int bit;
	int min;

	public boolean isDone(int value)
	{
		return bit >= 0 ? (value >>> bit & 1) == 1 : value >= min;
	}
}
