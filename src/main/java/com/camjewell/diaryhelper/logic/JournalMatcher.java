package com.camjewell.diaryhelper.logic;

import com.camjewell.diaryhelper.data.DiaryTask;
import com.camjewell.diaryhelper.data.Tier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.Value;

/**
 * Matches the lines of an opened diary journal to tasks, joining tasks that wrap over several lines.
 */
public final class JournalMatcher
{
	private static final String STRIKE = "<str>";
	/** Where RuneLite's Diary Requirements plugin starts the text it adds. */
	private static final String ADDED_REQUIREMENTS = "<col=ffffff>(";

	private JournalMatcher()
	{
	}

	@Value
	public static class Result
	{
		/** Task id to whether its line is crossed out. */
		Map<String, Boolean> crossedOut;
		List<String> unmatched;
	}

	public static Result match(List<String> lines, Collection<DiaryTask> tasks)
	{
		Map<String, String> idByText = new LinkedHashMap<>();
		for (DiaryTask task : tasks)
		{
			idByText.put(normalize(task.getText()), task.getId());
			if (!task.getJournalText().isEmpty())
			{
				idByText.put(normalize(task.getJournalText()), task.getId());
			}
		}

		Map<String, Boolean> crossedOut = new LinkedHashMap<>();
		List<String> unmatched = new ArrayList<>();
		int line = 0;
		while (line < lines.size())
		{
			String joined = "";
			String matchedId = null;
			int next = line + 1;
			for (int end = line; end < lines.size(); end++)
			{
				joined += normalize(lines.get(end));
				String prefix = joined;
				if (joined.isEmpty() || idByText.keySet().stream().noneMatch(text -> text.startsWith(prefix)))
				{
					break;
				}
				if (idByText.containsKey(joined))
				{
					matchedId = idByText.get(joined);
					next = end + 1;
				}
			}

			if (matchedId != null)
			{
				crossedOut.put(matchedId, lines.get(line).contains(STRIKE));
			}
			else if (!normalize(lines.get(line)).isEmpty() && !isTierHeading(lines.get(line)))
			{
				unmatched.add(lines.get(line));
			}
			line = next;
		}
		return new Result(crossedOut, unmatched);
	}

	/** Lower-case letters and digits only, without tags. */
	public static String normalize(String text)
	{
		if (text == null)
		{
			return "";
		}
		int added = text.indexOf(ADDED_REQUIREMENTS);
		String own = added < 0 ? text : text.substring(0, added);
		return own.replaceAll("<[^>]*>", "").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
	}

	private static boolean isTierHeading(String line)
	{
		String text = normalize(line);
		for (Tier tier : Tier.values())
		{
			if (text.equals(normalize(tier.getDisplayName())))
			{
				return true;
			}
		}
		return false;
	}
}
