package com.camjewell.diaryhelper.logic;

import com.camjewell.diaryhelper.data.DiaryItem;
import com.camjewell.diaryhelper.data.DiaryVar;
import java.util.Map;
import javax.annotation.Nullable;
import lombok.Builder;
import lombok.Singular;
import lombok.Value;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;

/**
 * Everything the status logic needs to know about the account at one moment.
 * A value missing from a map means it hasn't been read, never that it is zero.
 */
@Value
@Builder(toBuilder = true)
public class AccountSnapshot
{
	private static final ItemCount NONE = new ItemCount(0, 0, 0);

	@Singular
	Map<Skill, Integer> levels;
	@Singular
	Map<Quest, QuestState> quests;
	@Singular
	Map<DiaryVar, Integer> vars;
	@Singular
	Map<DiaryItem, ItemCount> items;
	int questPoints;
	int combatLevel;
	/** Null until the player has checked it on an ogre bow. */
	@Nullable
	Integer chompyKills;
	/** Whether the bank has been opened on this account since the plugin was installed. */
	boolean bankSeen;

	public ItemCount count(DiaryItem item)
	{
		return items.getOrDefault(item, NONE);
	}
}
