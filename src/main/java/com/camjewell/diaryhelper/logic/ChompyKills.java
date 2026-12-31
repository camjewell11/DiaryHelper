package com.camjewell.diaryhelper.logic;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.annotation.Nullable;

/**
 * Follows the chompy bird total through the game's messages, because no variable holds it.
 */
public final class ChompyKills
{
	/** From the "Check kills" option on an ogre bow. */
	private static final Pattern TOTAL = Pattern.compile("scratched up a total of ([\\d,]+) chompy");
	private static final String NO_KILLS = "You've scratched up no kills yet";
	private static final String KILL = "You scratch a notch on your bow for the chompy bird kill.";

	private ChompyKills()
	{
	}

	/**
	 * The total after this message, without tags.
	 *
	 * @param known the total before it, or null if it was never checked
	 */
	@Nullable
	public static Integer after(String message, @Nullable Integer known)
	{
		Matcher total = TOTAL.matcher(message);
		if (total.find())
		{
			return Integer.valueOf(total.group(1).replace(",", ""));
		}
		if (message.startsWith(NO_KILLS))
		{
			return 0;
		}
		return known != null && message.equals(KILL) ? Integer.valueOf(known + 1) : known;
	}
}
