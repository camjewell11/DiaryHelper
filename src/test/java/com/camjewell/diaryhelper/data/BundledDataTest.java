package com.camjewell.diaryhelper.data;

import com.camjewell.diaryhelper.Fixtures;
import com.camjewell.diaryhelper.logic.JournalMatcher;
import com.camjewell.diaryhelper.logic.Requirement;
import com.camjewell.diaryhelper.logic.Requirements;
import com.camjewell.diaryhelper.logic.TaskFacts;
import java.io.StringReader;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.runelite.api.Quest;
import net.runelite.http.api.RuneLiteAPI;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import org.junit.Test;

public class BundledDataTest
{
	private static final List<DiaryRegion> REGIONS = Fixtures.bundled();

	private static List<DiaryTask> tasks()
	{
		return REGIONS.stream().flatMap(region -> region.getTasks().stream()).collect(Collectors.toList());
	}

	/** Easy, medium, hard, elite; the same in the wiki and Quest Helper. */
	@Test
	public void everyTierHasItsTasks()
	{
		Map<String, int[]> expected = new HashMap<>();
		expected.put("ARDOUGNE", new int[]{10, 12, 12, 8});
		expected.put("DESERT", new int[]{11, 12, 10, 6});
		expected.put("FALADOR", new int[]{11, 14, 11, 6});
		expected.put("FREMENNIK", new int[]{10, 9, 9, 6});
		expected.put("KANDARIN", new int[]{11, 14, 11, 7});
		expected.put("KARAMJA", new int[]{10, 19, 10, 5});
		expected.put("KOUREND", new int[]{12, 13, 10, 8});
		expected.put("LUMBRIDGE", new int[]{12, 12, 11, 6});
		expected.put("MORYTANIA", new int[]{11, 11, 10, 6});
		expected.put("VARROCK", new int[]{14, 13, 10, 5});
		expected.put("WESTERN", new int[]{11, 13, 13, 7});
		expected.put("WILDERNESS", new int[]{12, 11, 10, 7});

		assertEquals(expected.size(), REGIONS.size());
		for (DiaryRegion region : REGIONS)
		{
			int[] counts = Arrays.stream(Tier.values())
				.mapToInt(tier -> (int) region.getTasks().stream().filter(task -> task.getTier() == tier).count())
				.toArray();
			assertArrayEquals(region.getId(), expected.get(region.getId().toUpperCase()), counts);
		}
		assertEquals(492, tasks().size());
	}

	@Test
	public void idsAreUnique()
	{
		Set<String> ids = new HashSet<>();
		tasks().forEach(task -> assertTrue(task.getId(), ids.add(task.getId())));
	}

	@Test
	public void noTwoTasksShareACompletionFlag()
	{
		Map<Completion, String> seen = new HashMap<>();
		for (DiaryTask task : tasks())
		{
			String other = seen.put(task.getCompletion(), task.getId());
			assertEquals(task.getId() + " and " + other, null, other);
		}
	}

	@Test
	public void requirementsAreNeverEmptyOrRepeated()
	{
		for (DiaryTask task : tasks())
		{
			for (Requirement requirement : TaskFacts.find(task, Requirement.class))
			{
				assertFalse(task.getId(), requirement.describe().trim().isEmpty());
			}
			assertEquals(task.getId(), task.getRequirements().size(), new HashSet<>(task.getRequirements()).size());
		}
	}

	/** A quest without a variable would never be refreshed. */
	@Test
	public void everyQuestIsWatched()
	{
		Set<Quest> watched = Arrays.stream(QuestVar.values()).map(QuestVar::getQuest).collect(Collectors.toSet());
		assertEquals(QuestVar.values().length, watched.size());
		for (DiaryTask task : tasks())
		{
			TaskFacts.find(task, Requirements.QuestProgress.class)
				.forEach(quest -> assertTrue(task.getId(), watched.contains(quest.getQuest())));
		}
	}

	@Test
	public void everyTextIsFilledInAndLinksToTheWiki()
	{
		for (DiaryTask task : tasks())
		{
			assertTrue(task.getId(), task.getWiki().startsWith("https://oldschool.runescape.wiki/w/"));
			task.getSteps().forEach(step -> assertFalse(task.getId(), step.trim().isEmpty()));
		}
	}

	/** Otherwise one journal line could be taken for another task. */
	@Test
	public void everyTaskIsRecognisedInItsOwnJournal()
	{
		for (DiaryRegion region : REGIONS)
		{
			for (boolean journal : new boolean[]{false, true})
			{
				List<String> lines = region.getTasks().stream()
					.map(task -> journal && !task.getJournalText().isEmpty() ? task.getJournalText() : task.getText())
					.collect(Collectors.toList());
				JournalMatcher.Result result = JournalMatcher.match(lines, region.getTasks());
				assertEquals(region.getId(), region.getTasks().size(), result.getCrossedOut().size());
				assertEquals(region.getId(), List.of(), result.getUnmatched());
			}
		}
	}

	private static Set<String> desert(int tasks, int mediumCount)
	{
		DiaryRegion desert = REGIONS.stream().filter(region -> region.getName().equals("Desert")).findFirst().get();
		return desert.completed(var -> var == DiaryVar.DESERT_1 ? tasks
			: var == DiaryVar.DESERT_MED_COUNT ? mediumCount : 0);
	}

	@Test
	public void ironmenCanCompleteThePollnivneachTeleport()
	{
		String teleport = "desert_medium_11";
		int otherMediumTasks = 0b1011_1111_1111 << 12;
		// Ironmen: the game counts all 12, but the usual bit stays off
		assertEquals(12, desert(otherMediumTasks, 12).size());
		assertTrue(desert(otherMediumTasks, 12).contains(teleport));
		assertFalse(desert(otherMediumTasks, 11).contains(teleport));
		assertFalse(desert(1 << 12, 1).contains(teleport));
		assertEquals(Set.of(teleport), desert(0, 1));
		// Everyone else has the bit
		assertEquals(Set.of(teleport), desert(1 << 22, 1));
	}

	@Test
	public void malformedDataIsRejected()
	{
		String start = "{region:'x',name:'x',journalTitle:'x',wiki:'x',tasks:[{id:'a',tier:'EASY',text:'t',"
			+ "done:{var:'VARROCK_1',bit:1},steps:['s'],location:'l',wiki:'w',requires:";
		DiaryLoader loader = new DiaryLoader(RuneLiteAPI.GSON);
		assertEquals(1, loader.parse(new StringReader(start + "{skill:'MAGIC',level:25}}]}")).getTasks().size());
		for (String bad : List.of("{}", "{skill:'MAGICK',level:25}", "{skill:'MAGIC'}", "{any:[{combat:3}]}",
			"{quest:'NO_SUCH_QUEST',state:'FINISHED'}", "{skill:'MAGIC',level:25,combat:3}"))
		{
			try
			{
				loader.parse(new StringReader(start + bad + "}]}"));
			}
			catch (IllegalArgumentException expected)
			{
				continue;
			}
			fail("Accepted " + bad);
		}
	}
}
