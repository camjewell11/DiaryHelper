package com.camjewell.diaryhelper.client;

import com.camjewell.diaryhelper.data.DiaryItem;
import com.camjewell.diaryhelper.data.DiaryRegion;
import com.camjewell.diaryhelper.data.DiaryTask;
import com.camjewell.diaryhelper.data.DiaryVar;
import com.camjewell.diaryhelper.data.QuestVar;
import com.camjewell.diaryhelper.logic.AccountSnapshot;
import com.camjewell.diaryhelper.logic.ItemCount;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Player;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.VarPlayerID;

/**
 * Reads the account from the client. Everything here has to run on the client thread.
 */
public class AccountReader
{
	private final Client client;

	private Map<Quest, QuestState> quests = new EnumMap<>(Quest.class);

	@Inject
	AccountReader(Client client)
	{
		this.client = client;
	}

	/** Runs a client script per quest, so only call it when a quest may have changed. */
	public void readQuests()
	{
		Map<Quest, QuestState> states = new EnumMap<>(Quest.class);
		for (QuestVar questVar : QuestVar.values())
		{
			states.put(questVar.getQuest(), questVar.getQuest().getState(client));
		}
		quests = states;
	}

	public void reset()
	{
		quests = new EnumMap<>(Quest.class);
	}

	/**
	 * @param bank last-seen bank amounts, or null if the bank has never been seen
	 */
	public AccountSnapshot read(Map<DiaryItem, Integer> bank)
	{
		AccountSnapshot.AccountSnapshotBuilder builder = AccountSnapshot.builder()
			.quests(quests)
			.questPoints(client.getVarpValue(VarPlayerID.QP))
			.bankSeen(bank != null);

		for (Skill skill : Skill.values())
		{
			builder.level(skill, client.getRealSkillLevel(skill));
		}
		for (DiaryVar var : DiaryVar.values())
		{
			builder.var(var, value(var));
		}

		Player player = client.getLocalPlayer();
		builder.combatLevel(player == null ? 0 : player.getCombatLevel());

		Map<DiaryItem, Integer> inventory = count(client.getItemContainer(InventoryID.INV));
		Map<DiaryItem, Integer> equipment = count(client.getItemContainer(InventoryID.WORN));
		for (DiaryItem item : DiaryItem.values())
		{
			ItemCount count = new ItemCount(inventory.getOrDefault(item, 0), equipment.getOrDefault(item, 0),
				bank == null ? 0 : bank.getOrDefault(item, 0));
			if (count.total() > 0)
			{
				builder.item(item, count);
			}
		}
		return builder.build();
	}

	public Set<String> readCompleted(DiaryRegion region)
	{
		Set<String> completed = new HashSet<>();
		for (DiaryTask task : region.getTasks())
		{
			if (task.getCompletion().isDone(value(task.getCompletion().getVar())))
			{
				completed.add(task.getId());
			}
		}
		return completed;
	}

	/** Amounts of the items the diaries use; items that aren't there are left out. */
	public Map<DiaryItem, Integer> count(ItemContainer container)
	{
		Map<DiaryItem, Integer> counts = new EnumMap<>(DiaryItem.class);
		if (container == null)
		{
			return counts;
		}
		Map<Integer, Integer> quantities = new HashMap<>();
		for (Item item : container.getItems())
		{
			// Placeholders have a quantity of 0 or their own item id, so they never count
			if (item.getId() >= 0 && item.getQuantity() > 0)
			{
				quantities.merge(item.getId(), item.getQuantity(), AccountReader::addCapped);
			}
		}
		for (DiaryItem diaryItem : DiaryItem.values())
		{
			int total = 0;
			for (int id : diaryItem.getItemIds())
			{
				total = addCapped(total, quantities.getOrDefault(id, 0));
			}
			if (total > 0)
			{
				counts.put(diaryItem, total);
			}
		}
		return counts;
	}

	private static int addCapped(int a, int b)
	{
		return (int) Math.min(Integer.MAX_VALUE, (long) a + b);
	}

	private int value(DiaryVar var)
	{
		return var.isVarbit() ? client.getVarbitValue(var.getId()) : client.getVarpValue(var.getId());
	}
}
