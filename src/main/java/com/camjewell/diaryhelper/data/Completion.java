package com.camjewell.diaryhelper.data;

import javax.annotation.Nullable;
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
	/**
	 * The game's count of completed tasks in the tier, or null. Set when some accounts store the task elsewhere:
	 * ironmen have their own version of the Pollnivneach teleport.
	 */
	@Nullable
	DiaryVar tierCount;

	public boolean isDone(int value)
	{
		return bit >= 0 ? (value >>> bit & 1) == 1 : value >= min;
	}
}
