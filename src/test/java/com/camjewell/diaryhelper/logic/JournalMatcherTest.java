package com.camjewell.diaryhelper.logic;

import com.camjewell.diaryhelper.Fixtures;
import com.camjewell.diaryhelper.data.DiaryTask;
import com.camjewell.diaryhelper.data.Tier;
import java.util.List;
import java.util.Map;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class JournalMatcherTest
{
	private static final List<DiaryTask> TASKS = List.of(
		Fixtures.task("tea", Tier.EASY, "Steal from the Tea stall.", 1),
		Fixtures.task("silk", Tier.EASY, "Steal from the Tea stall. Then sell it.", 1),
		Fixtures.withJournalText(Fixtures.task("mine", Tier.EASY, "Mine some Iron.", 1), "Mine some iron ore."));

	private static JournalMatcher.Result match(String... lines)
	{
		return JournalMatcher.match(List.of(lines), TASKS);
	}

	@Test
	public void readsCrossedOutAndOpenLines()
	{
		JournalMatcher.Result result = match("<col=000080>Easy</col>", "", "<str>Mine some Iron.</str>",
			"Steal from the Tea stall.");
		assertEquals(Map.of("mine", true, "tea", false), result.getCrossedOut());
		assertEquals(List.of(), result.getUnmatched());
	}

	@Test
	public void joinsWrappedLinesAndPrefersTheLongestTask()
	{
		assertEquals(Map.of("silk", true),
			match("<str>Steal from the Tea stall.", "<str>Then sell it.").getCrossedOut());
	}

	@Test
	public void acceptsTheOtherWording()
	{
		assertEquals(Map.of("mine", false), match("Mine some iron ore.").getCrossedOut());
	}

	@Test
	public void ignoresRequirementsAddedByRuneLite()
	{
		assertEquals(Map.of("mine", false),
			match("Mine some Iron.<col=ffffff>(<col=ff0000>15 Mining<col=ffffff>)").getCrossedOut());
	}

	@Test
	public void reportsUnknownLines()
	{
		JournalMatcher.Result result = match("Dance on a table.", "Mine some Iron.");
		assertEquals(List.of("Dance on a table."), result.getUnmatched());
		assertEquals(Map.of("mine", false), result.getCrossedOut());
	}
}
