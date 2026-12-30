package com.camjewell.diaryhelper;

import com.camjewell.diaryhelper.data.Completion;
import com.camjewell.diaryhelper.data.DiaryItem;
import com.camjewell.diaryhelper.data.DiaryLoader;
import com.camjewell.diaryhelper.data.DiaryRegion;
import com.camjewell.diaryhelper.data.DiaryTask;
import com.camjewell.diaryhelper.data.DiaryVar;
import com.camjewell.diaryhelper.data.ItemNeed;
import com.camjewell.diaryhelper.data.QuestVar;
import com.camjewell.diaryhelper.data.Tier;
import com.camjewell.diaryhelper.logic.AccountSnapshot;
import com.camjewell.diaryhelper.logic.BoostPool;
import com.camjewell.diaryhelper.logic.DiaryView;
import com.camjewell.diaryhelper.logic.RegionProgress;
import com.camjewell.diaryhelper.logic.Requirement;
import com.camjewell.diaryhelper.logic.Requirements;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import net.runelite.http.api.RuneLiteAPI;

/** Made-up tasks and accounts for the tests. */
public final class Fixtures
{
	private Fixtures()
	{
	}

	public static List<DiaryRegion> bundled()
	{
		return new DiaryLoader(RuneLiteAPI.GSON).loadAll();
	}

	public static Requirement skill(Skill skill, int level)
	{
		return new Requirements.SkillLevel(skill, level, true, false, false);
	}

	public static Requirement unboostable(Skill skill, int level)
	{
		return new Requirements.SkillLevel(skill, level, false, false, false);
	}

	public static DiaryTask task(String id, Tier tier, String text, int steps, Requirement... requirements)
	{
		return new DiaryTask(id, tier, text, "", new Completion(DiaryVar.VARROCK_1, 1, 0, null), List.of(requirements),
			Collections.<ItemNeed>emptyList(), Collections.nCopies(steps, "Step"), List.of(), "Somewhere", "", List.of());
	}

	public static DiaryTask withJournalText(DiaryTask task, String journalText)
	{
		return new DiaryTask(task.getId(), task.getTier(), task.getText(), journalText, task.getCompletion(),
			task.getRequirements(), task.getItems(), task.getSteps(), task.getNotes(), task.getLocation(),
			task.getWiki(), task.getUnverified());
	}

	public static DiaryTask withItem(DiaryTask task, DiaryItem item)
	{
		return new DiaryTask(task.getId(), task.getTier(), task.getText(), "", task.getCompletion(),
			task.getRequirements(), List.of(new ItemNeed(item, 1, false, "")), task.getSteps(), task.getNotes(),
			task.getLocation(), task.getWiki(), task.getUnverified());
	}

	public static DiaryRegion region(String id, String name, DiaryTask... tasks)
	{
		return new DiaryRegion(id, name, name, "", List.of(tasks));
	}

	/** Every skill at the same level and every quest in the same state. */
	public static AccountSnapshot account(int level, QuestState quests)
	{
		AccountSnapshot.AccountSnapshotBuilder builder = AccountSnapshot.builder().combatLevel(level).questPoints(level);
		for (Skill skill : Skill.values())
		{
			builder.level(skill, level);
		}
		for (QuestVar quest : QuestVar.values())
		{
			builder.quest(quest.getQuest(), quests);
		}
		for (DiaryVar var : DiaryVar.values())
		{
			builder.var(var, 0);
		}
		return builder.build();
	}

	/** A view with every region synced. */
	public static DiaryView view(AccountSnapshot account, BoostPool boosts, Set<String> completed,
		List<DiaryRegion> regions)
	{
		Map<String, RegionProgress> progress = new HashMap<>();
		regions.forEach(region -> progress.put(region.getId(), new RegionProgress(completed, 1_700_000_000_000L)));
		return DiaryView.create(regions, account, progress, boosts, true);
	}
}
