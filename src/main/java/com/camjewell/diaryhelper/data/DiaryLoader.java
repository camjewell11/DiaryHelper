package com.camjewell.diaryhelper.data;

import com.camjewell.diaryhelper.logic.Requirement;
import com.camjewell.diaryhelper.logic.Requirements;
import com.google.gson.Gson;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.runelite.api.Quest;
import net.runelite.api.Skill;

/**
 * Reads the bundled diary data. Anything malformed fails loudly, so mistakes are caught by the tests.
 */
public class DiaryLoader
{
	private static final String FOLDER = "/com/camjewell/diaryhelper/diaries/";
	private static final String[] FILES = {
		"ardougne.json", "desert.json", "falador.json", "fremennik.json", "kandarin.json", "karamja.json",
		"kourend.json", "lumbridge.json", "morytania.json", "varrock.json", "western.json", "wilderness.json"
	};

	private final Gson gson;

	public DiaryLoader(Gson gson)
	{
		this.gson = gson;
	}

	public List<DiaryRegion> loadAll()
	{
		List<DiaryRegion> regions = new ArrayList<>();
		Set<String> ids = new HashSet<>();
		for (String file : FILES)
		{
			DiaryRegion region = load(file);
			for (DiaryTask task : region.getTasks())
			{
				check(ids.add(task.getId()), task.getId(), "duplicate id");
			}
			regions.add(region);
		}
		return Collections.unmodifiableList(regions);
	}

	private DiaryRegion load(String file)
	{
		try (InputStream in = DiaryLoader.class.getResourceAsStream(FOLDER + file))
		{
			if (in == null)
			{
				throw new IllegalStateException("Missing diary data " + file);
			}
			try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8))
			{
				return parse(reader);
			}
		}
		catch (IOException e)
		{
			throw new IllegalStateException("Unable to read diary data " + file, e);
		}
	}

	DiaryRegion parse(Reader reader)
	{
		RegionJson json = gson.fromJson(reader, RegionJson.class);
		List<DiaryTask> tasks = new ArrayList<>();
		for (TaskJson task : json.tasks)
		{
			tasks.add(task(task));
		}
		return new DiaryRegion(text(json.region, "region", "region"), text(json.name, json.region, "name"),
			text(json.journalTitle, json.region, "journalTitle"), text(json.wiki, json.region, "wiki"),
			Collections.unmodifiableList(tasks));
	}

	private static DiaryTask task(TaskJson json)
	{
		String id = text(json.id, "task", "id");
		check(json.tier != null, id, "missing or unknown tier");
		check(json.done != null, id, "missing completion variable");

		List<Requirement> requirements = new ArrayList<>();
		if (json.requires != null)
		{
			// A top-level "all" is the task's own list
			if (json.requires.all != null)
			{
				requirements.addAll(children(json.requires.all, id));
			}
			else
			{
				requirements.add(requirement(json.requires, id));
			}
		}

		List<ItemNeed> items = new ArrayList<>();
		for (ItemJson item : orEmpty(json.items))
		{
			check(item.item != null, id, "unknown item");
			check(item.qty > 0, id, "item quantity must be positive");
			items.add(new ItemNeed(item.item, item.qty, item.optional, item.note == null ? "" : item.note));
		}

		check(!orEmpty(json.steps).isEmpty(), id, "no steps");
		return new DiaryTask(id, json.tier, text(json.text, id, "text"),
			json.journalText == null ? "" : json.journalText, completion(json.done, id),
			Collections.unmodifiableList(requirements), Collections.unmodifiableList(items), orEmpty(json.steps),
			orEmpty(json.notes), text(json.location, id, "location"), text(json.wiki, id, "wiki"),
			orEmpty(json.unverified));
	}

	private static Completion completion(DoneJson json, String id)
	{
		check(json.var != null, id, "unknown completion variable");
		check((json.bit == null) != (json.min == null), id, "completion needs either a bit or a minimum");
		check(json.bit == null || json.bit >= 0 && json.bit < 32, id, "bit out of range");
		check(json.min == null || json.min > 0, id, "minimum must be positive");
		return new Completion(json.var, json.bit == null ? -1 : json.bit, json.min == null ? 0 : json.min,
			json.tierCount);
	}

	private static List<Requirement> children(List<RequirementJson> list, String id)
	{
		check(list.size() > 1, id, "a group needs at least two requirements");
		List<Requirement> requirements = new ArrayList<>();
		for (RequirementJson json : list)
		{
			requirements.add(requirement(json, id));
		}
		return requirements;
	}

	private static Requirement requirement(RequirementJson json, String id)
	{
		Requirement result = null;
		int kinds = 0;
		if (json.all != null)
		{
			kinds++;
			result = new Requirements.All(children(json.all, id));
		}
		if (json.any != null)
		{
			kinds++;
			result = new Requirements.Any(children(json.any, id));
		}
		if (json.skill != null)
		{
			kinds++;
			check(json.level > 1 && json.level <= 99, id, "level out of range");
			result = new Requirements.SkillLevel(json.skill, json.level, json.boostable, json.house,
				json.saw);
		}
		if (json.skills != null)
		{
			kinds++;
			check(json.skills.size() > 1 && !json.skills.contains(null), id, "missing or unknown skill");
			check(json.total > 0, id, "total must be positive");
			result = new Requirements.SkillTotal(json.skills, json.total);
		}
		if (json.anySkill > 0)
		{
			kinds++;
			result = new Requirements.AnySkill(json.anySkill);
		}
		if (json.allQuests)
		{
			kinds++;
			result = new Requirements.AllQuests();
		}
		if (json.quest != null)
		{
			kinds++;
			check(json.state != null, id, "missing or unknown quest state");
			result = new Requirements.QuestProgress(json.quest, json.state, json.note == null ? "" : json.note);
		}
		if (json.questPoints > 0)
		{
			kinds++;
			result = new Requirements.QuestPoints(json.questPoints);
		}
		if (json.combat > 0)
		{
			kinds++;
			result = new Requirements.CombatLevel(json.combat);
		}
		if (json.chompyKills > 0)
		{
			kinds++;
			result = new Requirements.ChompyBirds(json.chompyKills);
		}
		if (json.var != null)
		{
			kinds++;
			check(json.min > 0, id, "minimum must be positive");
			result = new Requirements.VarAtLeast(json.var, json.min, text(json.label, id, "label"));
		}
		if (json.gear != null)
		{
			kinds++;
			check(!json.gear.contains(null), id, "unknown gear");
			check(json.count > 0 && json.count <= json.gear.size(), id, "gear count out of range");
			result = new Requirements.OwnedGear(json.gear, json.count, text(json.label, id, "label"));
		}
		if (json.check != null)
		{
			kinds++;
			result = new Requirements.ManualCheck(text(json.check, id, "check"));
		}
		check(kinds == 1, id, "a requirement needs exactly one known kind, found " + kinds);
		return result;
	}

	private static <T> List<T> orEmpty(List<T> list)
	{
		return list == null ? Collections.emptyList() : Collections.unmodifiableList(list);
	}

	private static String text(String value, String id, String field)
	{
		check(value != null && !value.trim().isEmpty(), id, "missing " + field);
		return value;
	}

	private static void check(boolean valid, String id, String problem)
	{
		if (!valid)
		{
			throw new IllegalArgumentException(id + ": " + problem);
		}
	}

	// Gson leaves an enum null when the name is unknown, which the checks above turn into an error.

	private static class RegionJson
	{
		String region;
		String name;
		String journalTitle;
		String wiki;
		List<TaskJson> tasks;
	}

	private static class TaskJson
	{
		String id;
		Tier tier;
		String text;
		String journalText;
		DoneJson done;
		RequirementJson requires;
		List<ItemJson> items;
		List<String> steps;
		List<String> notes;
		String location;
		String wiki;
		List<String> unverified;
	}

	private static class DoneJson
	{
		DiaryVar var;
		Integer bit;
		Integer min;
		DiaryVar tierCount;
	}

	private static class ItemJson
	{
		DiaryItem item;
		int qty = 1;
		boolean optional;
		String note;
	}

	private static class RequirementJson
	{
		List<RequirementJson> all;
		List<RequirementJson> any;
		Skill skill;
		int level;
		boolean boostable = true;
		boolean house;
		boolean saw;
		List<Skill> skills;
		int total;
		int anySkill;
		boolean allQuests;
		Quest quest;
		Requirements.QuestStage state;
		String note;
		int questPoints;
		int combat;
		int chompyKills;
		DiaryVar var;
		int min;
		String label;
		List<DiaryItem> gear;
		int count;
		String check;
	}
}
