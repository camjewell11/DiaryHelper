package com.camjewell.diaryhelper;

import com.camjewell.diaryhelper.client.AccountReader;
import com.camjewell.diaryhelper.client.ProgressStore;
import com.camjewell.diaryhelper.data.DiaryItem;
import com.camjewell.diaryhelper.data.DiaryLoader;
import com.camjewell.diaryhelper.data.DiaryRegion;
import com.camjewell.diaryhelper.data.DiaryTask;
import com.camjewell.diaryhelper.data.DiaryVar;
import com.camjewell.diaryhelper.data.QuestVar;
import com.camjewell.diaryhelper.logic.AccountSnapshot;
import com.camjewell.diaryhelper.logic.ChompyKills;
import com.camjewell.diaryhelper.logic.DiaryView;
import com.camjewell.diaryhelper.logic.JournalMatcher;
import com.camjewell.diaryhelper.logic.RegionProgress;
import com.camjewell.diaryhelper.ui.DiaryHelperPanel;
import com.camjewell.diaryhelper.ui.PanelState;
import com.google.gson.Gson;
import com.google.inject.Provides;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.StatChanged;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.client.game.SkillIconManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.Text;

@Slf4j
@PluginDescriptor(
	name = "Diary Helper",
	description = "Shows which achievement diary tasks you can do right now, and what is stopping you from doing the rest",
	tags = {"achievement", "diary", "diaries", "tasks", "requirements", "boost"}
)
public class DiaryHelperPlugin extends Plugin
{
	/** Variables arrive around login, so wait before trusting them. */
	private static final int TICKS_BEFORE_SYNC = 2;
	private static final String JOURNAL_TITLE = "achievementdiary";

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private ConfigManager configManager;

	@Inject
	private DiaryHelperConfig config;

	@Inject
	private Gson gson;

	@Inject
	private AccountReader reader;

	@Inject
	private ProgressStore store;

	@Inject
	private SkillIconManager skillIcons;

	private NavigationButton navigationButton;
	/** Only used on the Swing thread. */
	private DiaryHelperPanel panel;

	// Everything below is only used on the client thread, apart from startUp
	private final Set<Integer> watchedVarbits = new HashSet<>();
	private final Set<Integer> watchedVarps = new HashSet<>();
	private final Set<Integer> questVarbits = new HashSet<>();
	private final Set<Integer> questVarps = new HashSet<>();
	private final Map<String, RegionProgress> progress = new HashMap<>();
	private List<DiaryRegion> regions = Collections.emptyList();
	private Map<DiaryItem, Integer> bank;
	private Integer chompyKills;
	private AccountSnapshot account;
	private DiaryView shown;
	private int ticksUntilReady;
	private boolean ready;
	private boolean accountDirty;
	private boolean questsDirty;
	private boolean running;

	@Provides
	DiaryHelperConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(DiaryHelperConfig.class);
	}

	@Override
	protected void startUp()
	{
		List<DiaryRegion> loaded = new DiaryLoader(gson).loadAll();
		panel = new DiaryHelperPanel(new PanelState(
			key -> configManager.getConfiguration(DiaryHelperConfig.GROUP, key),
			(key, value) -> configManager.setConfiguration(DiaryHelperConfig.GROUP, key, value), gson),
			skillIcons);
		navigationButton = NavigationButton.builder()
			.tooltip("Diary Helper")
			.icon(ImageUtil.loadImageResource(DiaryHelperPlugin.class, "panel_icon.png"))
			.priority(7)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navigationButton);

		clientThread.invoke(() ->
		{
			running = true;
			regions = loaded;
			watchVars();
			loadSaved();
			if (client.getGameState() == GameState.LOGGED_IN)
			{
				ticksUntilReady = TICKS_BEFORE_SYNC;
			}
			show();
		});
	}

	@Override
	protected void shutDown()
	{
		clientToolbar.removeNavigation(navigationButton);
		navigationButton = null;
		panel.close();
		panel = null;

		clientThread.invoke(() ->
		{
			running = false;
			stopReading();
			forgetAccount();
			regions = Collections.emptyList();
			shown = null;
		});
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGGED_IN)
		{
			// Also fires after every loading screen, when there is nothing new to wait for
			if (!ready && ticksUntilReady == 0)
			{
				ticksUntilReady = TICKS_BEFORE_SYNC;
			}
		}
		else if (event.getGameState() == GameState.LOGIN_SCREEN || event.getGameState() == GameState.HOPPING)
		{
			stopReading();
			show();
		}
	}

	@Subscribe
	public void onRuneScapeProfileChanged(RuneScapeProfileChanged event)
	{
		clientThread.invoke(() ->
		{
			if (!running)
			{
				return;
			}
			forgetAccount();
			loadSaved();
			if (ready)
			{
				syncAll();
			}
			show();
		});
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (ticksUntilReady > 0 && --ticksUntilReady == 0)
		{
			ready = true;
			syncAll();
			return;
		}
		if (ready && (accountDirty || questsDirty))
		{
			refresh(false);
		}
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		boolean isVarbit = event.getVarbitId() != -1;
		int id = isVarbit ? event.getVarbitId() : event.getVarpId();
		if ((isVarbit ? questVarbits : questVarps).contains(id))
		{
			questsDirty = true;
		}
		else if ((isVarbit ? watchedVarbits : watchedVarps).contains(id))
		{
			accountDirty = true;
		}
	}

	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		// Fires for every bit of XP and every boost change; only a new real level matters
		Integer known = account == null ? null : account.getLevels().get(event.getSkill());
		if (known == null || known != event.getLevel())
		{
			accountDirty = true;
		}
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		if (event.getContainerId() == InventoryID.BANK)
		{
			Map<DiaryItem, Integer> counts = reader.count(event.getItemContainer());
			if (!counts.equals(bank))
			{
				bank = counts;
				store.saveBank(bank);
				accountDirty = true;
			}
		}
		else if (event.getContainerId() == InventoryID.INV || event.getContainerId() == InventoryID.WORN)
		{
			accountDirty = true;
		}
	}

	/** Runs before RuneLite's Diary Requirements plugin, which adds its own text to the journal. */
	@Subscribe(priority = 1)
	public void onWidgetLoaded(WidgetLoaded event)
	{
		if (event.getGroupId() == InterfaceID.QUESTSCROLL)
		{
			questsDirty = true;
		}
		else if (event.getGroupId() == InterfaceID.JOURNALSCROLL && ready)
		{
			readJournal();
		}
		else if (event.getGroupId() == InterfaceID.OBJECTBOX)
		{
			// The text is only filled in after the box has loaded
			clientThread.invokeLater(() ->
			{
				Widget text = client.getWidget(InterfaceID.Objectbox.TEXT);
				if (running && text != null)
				{
					readChompyKills(text.getText());
				}
			});
		}
	}

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		if (event.getType() == ChatMessageType.GAMEMESSAGE || event.getType() == ChatMessageType.SPAM)
		{
			readChompyKills(event.getMessage());
		}
	}

	private void readChompyKills(String message)
	{
		Integer kills = ChompyKills.after(Text.sanitizeMultilineText(message), chompyKills);
		if (!Objects.equals(kills, chompyKills))
		{
			chompyKills = kills;
			store.saveChompyKills(kills);
			accountDirty = true;
			log.debug("Chompy bird kills: {}", kills);
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (DiaryHelperConfig.GROUP.equals(event.getGroup()) && DiaryHelperConfig.BOOSTS_KEY.equals(event.getKey()))
		{
			clientThread.invoke(this::show);
		}
	}

	private void watchVars()
	{
		watchedVarps.add(VarPlayerID.QP);
		for (DiaryVar var : DiaryVar.values())
		{
			(var.isVarbit() ? watchedVarbits : watchedVarps).add(var.getId());
		}
		for (QuestVar var : QuestVar.values())
		{
			(var.isVarbit() ? questVarbits : questVarps).add(var.getId());
		}
	}

	private void loadSaved()
	{
		progress.clear();
		progress.putAll(store.loadProgress(regions));
		bank = store.loadBank();
		chompyKills = store.loadChompyKills();
	}

	private void forgetAccount()
	{
		account = null;
		reader.reset();
		progress.clear();
		bank = null;
		chompyKills = null;
	}

	private void stopReading()
	{
		ready = false;
		ticksUntilReady = 0;
		accountDirty = false;
		questsDirty = false;
	}

	private void syncAll()
	{
		questsDirty = true;
		refresh(true);
	}

	/**
	 * @param sync whether this counts as a sync of every region, even if nothing changed
	 */
	private void refresh(boolean sync)
	{
		if (questsDirty)
		{
			reader.readQuests();
		}
		questsDirty = false;
		accountDirty = false;
		account = reader.read(bank, chompyKills);
		for (DiaryRegion region : regions)
		{
			syncRegion(region, sync);
		}
		show();
	}

	private Set<String> syncRegion(DiaryRegion region, boolean force)
	{
		Set<String> completed = reader.readCompleted(region);
		RegionProgress known = progress.get(region.getId());
		if (force || known == null || !known.getCompleted().equals(completed))
		{
			RegionProgress synced = new RegionProgress(completed, System.currentTimeMillis());
			progress.put(region.getId(), synced);
			store.saveProgress(region.getId(), synced);
		}
		return completed;
	}

	private void readJournal()
	{
		Widget title = client.getWidget(InterfaceID.Journalscroll.TITLE);
		Widget textLayer = client.getWidget(InterfaceID.Journalscroll.TEXTLAYER);
		if (title == null || textLayer == null
			|| !JournalMatcher.normalize(title.getText()).startsWith(JOURNAL_TITLE))
		{
			return;
		}

		Widget[] children = textLayer.getStaticChildren();
		if (children == null || children.length == 0)
		{
			return;
		}
		String heading = JournalMatcher.normalize(children[0].getText());
		for (DiaryRegion region : regions)
		{
			if (heading.equals(JournalMatcher.normalize(region.getJournalTitle())))
			{
				Set<String> completed = syncRegion(region, true);
				compareJournal(region, children, completed);
				show();
				return;
			}
		}
		log.debug("No diary data for journal '{}'", children[0].getText());
	}

	/** The variables decide what is completed; the journal is only used to spot mistakes in the bundled data. */
	private void compareJournal(DiaryRegion region, Widget[] children, Set<String> completed)
	{
		List<String> lines = new ArrayList<>();
		for (int i = 1; i < children.length; i++)
		{
			lines.add(children[i].getText());
		}
		JournalMatcher.Result result = JournalMatcher.match(lines, region.getTasks());
		result.getUnmatched().forEach(line -> log.debug("{} journal line doesn't match a task: {}",
			region.getName(), line));

		int differences = 0;
		for (DiaryTask task : region.getTasks())
		{
			Boolean crossedOut = result.getCrossedOut().get(task.getId());
			if (crossedOut == null)
			{
				log.debug("{} journal has no line for {}: {}", region.getName(), task.getId(), task.getText());
			}
			else if (crossedOut != completed.contains(task.getId()))
			{
				differences++;
				log.debug("{} is {} in the journal but not in its variable", task.getId(),
					crossedOut ? "crossed out" : "open");
			}
		}
		log.debug("{} journal: matched {} of {} tasks, {} differ from their variable", region.getName(),
			result.getCrossedOut().size(), region.getTasks().size(), differences);
	}

	private void show()
	{
		if (!running)
		{
			return;
		}
		DiaryView view = DiaryView.create(regions, account, progress,
			config.countedBoosts().getPool(), ready);
		if (view.equals(shown))
		{
			return;
		}
		shown = view;
		SwingUtilities.invokeLater(() ->
		{
			if (panel != null)
			{
				panel.show(view);
			}
		});
	}
}
