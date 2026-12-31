package com.camjewell.diaryhelper.ui;

import com.camjewell.diaryhelper.Fixtures;
import com.camjewell.diaryhelper.data.DiaryItem;
import com.camjewell.diaryhelper.data.DiaryRegion;
import com.camjewell.diaryhelper.data.Tier;
import com.camjewell.diaryhelper.logic.AccountSnapshot;
import com.camjewell.diaryhelper.logic.Boost;
import com.camjewell.diaryhelper.logic.BoostChoice;
import com.camjewell.diaryhelper.logic.BoostPool;
import com.camjewell.diaryhelper.logic.DiaryView;
import com.camjewell.diaryhelper.logic.ItemCount;
import com.camjewell.diaryhelper.logic.TaskQuery;
import com.camjewell.diaryhelper.logic.TaskStatus;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import javax.imageio.ImageIO;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import net.runelite.client.game.SkillIconManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.laf.RuneLiteLAF;
import net.runelite.http.api.RuneLiteAPI;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeFalse;
import org.junit.Test;

/**
 * Draws every view off screen with all tasks. The pictures end up in build/panel.
 */
public class PanelTest
{
	private static final List<DiaryRegion> REGIONS = Fixtures.bundled();

	private final Map<String, String> saved = new HashMap<>();

	private static DiaryView view()
	{
		Set<String> done = REGIONS.stream().flatMap(region -> region.getTasks().stream())
			.filter(task -> task.getTier() == Tier.EASY).map(task -> task.getId()).collect(Collectors.toSet());
		return Fixtures.view(Fixtures.account(60, QuestState.IN_PROGRESS), new BoostPool(List.of(Boost.values())), done,
			REGIONS);
	}

	private PanelState state()
	{
		return new PanelState(saved::get, saved::put, RuneLiteAPI.GSON);
	}

	private void draw(String name, PanelState state, DiaryView view) throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			RuneLiteLAF.setup();
			DiaryHelperPanel panel = new DiaryHelperPanel(state, new SkillIconManager());
			panel.show(view);
			long start = System.nanoTime();
			panel.onActivate();
			long millis = (System.nanoTime() - start) / 1_000_000;
			int height = Math.max(1, panel.getPreferredSize().height);
			panel.setSize(PluginPanel.PANEL_WIDTH, height);
			layout(panel);
			System.out.println(name + ": " + millis + " ms, " + height + " px");
			checkWidths(name, panel);

			BufferedImage image = new BufferedImage(PluginPanel.PANEL_WIDTH, Math.min(height, 3000),
				BufferedImage.TYPE_INT_RGB);
			Graphics2D graphics = image.createGraphics();
			panel.printAll(graphics);
			graphics.dispose();
			File folder = new File("build/panel");
			folder.mkdirs();
			try
			{
				ImageIO.write(image, "png", new File(folder, name + ".png"));
			}
			catch (IOException e)
			{
				throw new UncheckedIOException(e);
			}
			panel.close();
		});
	}

	private static void layout(Component component)
	{
		component.doLayout();
		if (component instanceof Container)
		{
			for (Component child : ((Container) component).getComponents())
			{
				layout(child);
			}
		}
	}

	private static void checkWidths(String name, Container container)
	{
		for (Component child : container.getComponents())
		{
			if (!child.isVisible())
			{
				continue;
			}
			assertTrue(name + ": " + child, child.getX() >= 0 && child.getX() + child.getWidth() <= container.getWidth());
			if (child instanceof JPanel)
			{
				checkWidths(name, (Container) child);
			}
		}
	}

	/** Some letters start left of where they are drawn, and text areas cut off what is outside them. */
	@Test
	public void firstLettersAreNotCutOff()
	{
		for (Font font : List.of(Ui.SMALL, Ui.BODY, Ui.BODY_BOLD))
		{
			for (String letter : "ABCDEFGHIJKLMNOPQRSTUVWXYZ".split(""))
			{
				JTextArea area = Ui.text(letter, Color.WHITE, font, 40);
				int inset = area.getInsets().left;
				BufferedImage image = new BufferedImage(60, 40, BufferedImage.TYPE_INT_RGB);
				Graphics2D graphics = image.createGraphics();
				graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
				graphics.setFont(font);
				graphics.drawString(letter, 20, 25);
				graphics.dispose();
				for (int x = 0; x < 20 - inset; x++)
				{
					for (int y = 0; y < image.getHeight(); y++)
					{
						assertEquals(font.getSize() + letter, 0, image.getRGB(x, y) & 0xFFFFFF);
					}
				}
			}
		}
	}

	@Test
	public void overview() throws Exception
	{
		draw("overview", state(), view());
	}

	@Test
	public void loggedOutAndNotSynced() throws Exception
	{
		DiaryView view = DiaryView.create(REGIONS, null, Map.of(), BoostPool.none(), false);
		draw("not-synced", state(), view);
		PanelState state = state();
		state.setTab(PanelState.Tab.SKILLS);
		draw("skills-not-synced", state, view);
		state.setTab(PanelState.Tab.TASKS);
		draw("tasks-not-synced", state, view);
	}

	@Test
	public void everyRegionFullyExpanded() throws Exception
	{
		for (DiaryRegion region : REGIONS)
		{
			saved.clear();
			PanelState state = state();
			state.setRegionId(region.getId());
			for (Tier tier : Tier.values())
			{
				state.toggle(region.getId() + ":" + tier.name());
				state.toggle(region.getId() + ":" + tier.name() + ":SUMMARY");
			}
			region.getTasks().forEach(task -> state.toggle(task.getId()));
			draw("region-" + region.getId(), state, view());
		}
	}

	@Test
	public void tasksWithFilters() throws Exception
	{
		PanelState state = state();
		state.setTab(PanelState.Tab.TASKS);
		state.toggle("TASKS:FILTERS");
		draw("tasks", state, view());
	}

	@Test
	public void boostsAndGear() throws Exception
	{
		AccountSnapshot account = Fixtures.account(75, QuestState.FINISHED).toBuilder()
			.bankSeen(true)
			.level(Skill.CONSTRUCTION, 50)
			.item(DiaryItem.PLAIN_STEW, new ItemCount(0, 0, 4))
			.item(DiaryItem.ORANGE_SPICE, new ItemCount(3, 0, 6))
			.item(DiaryItem.EYE_HAT, new ItemCount(0, 1, 0))
			.build();
		for (String id : List.of("falador_elite_01", "varrock_elite_05", "varrock_elite_03",
			"morytania_elite_01", "western_hard_10", "kandarin_elite_06"))
		{
			saved.clear();
			PanelState state = state();
			state.setTab(PanelState.Tab.TASKS);
			state.toggle(id);
			state.getQuery().setSearch(REGIONS.stream().flatMap(region -> region.getTasks().stream())
				.filter(task -> task.getId().equals(id)).findFirst().get().getText());
			draw("boosts-" + id, state, Fixtures.view(account, BoostPool.none(), Set.of(), REGIONS));
		}
	}

	@Test
	public void boostableLevels() throws Exception
	{
		PanelState state = state();
		state.setTab(PanelState.Tab.TASKS);
		state.getQuery().setSkill(Skill.SMITHING);
		AccountSnapshot account = Fixtures.account(85, QuestState.NOT_STARTED);
		draw("boostable", state, Fixtures.view(account, BoostPool.none(), Set.of(), REGIONS));
		state.getQuery().setSkill(null);
		state.getQuery().setStatus(TaskStatus.CAN_BOOST);
		state.getQuery().setSearch("w");
		draw("boost-filter", state, Fixtures.view(Fixtures.account(78, QuestState.FINISHED), BoostChoice.EVERY.getPool(), Set.of(),
			REGIONS.stream().filter(region -> region.getName().startsWith("W")).collect(Collectors.toList())));
	}

	/** Syncing again, as opening a journal does, must not move what the player is looking at. */
	@Test
	public void staysInPlaceWhenDataChanges() throws Exception
	{
		assumeFalse(GraphicsEnvironment.isHeadless());
		DiaryView before = view();
		Set<String> done = new HashSet<>();
		REGIONS.forEach(region -> region.getTasks().stream().limit(12).forEach(task -> done.add(task.getId())));
		DiaryView synced = resynced(before);
		DiaryView progressed = Fixtures.view(Fixtures.account(61, QuestState.IN_PROGRESS), BoostPool.none(), done, REGIONS);
		for (String place : List.of("DIARIES", "TASKS", "SKILLS", "REGION"))
		{
			saved.clear();
			PanelState state = state();
			state.setTab(place.equals("REGION") ? PanelState.Tab.DIARIES : PanelState.Tab.valueOf(place));
			state.setRegionId(place.equals("REGION") ? "VARROCK" : "");
			state.toggle("VARROCK:HARD");
			state.toggle("VARROCK:ELITE");
			for (DiaryView next : List.of(synced, progressed))
			{
				assertEquals(place, List.of(), movesDuring(state, before, next));
			}
		}
	}

	/** Views that are too short to scroll must be as wide as the others. */
	@Test
	public void keepsItsWidthWithoutScrolling() throws Exception
	{
		assumeFalse(GraphicsEnvironment.isHeadless());
		SwingUtilities.invokeAndWait(() ->
		{
			RuneLiteLAF.setup();
			PanelState state = state();
			state.setTab(PanelState.Tab.TASKS);
			DiaryHelperPanel panel = new DiaryHelperPanel(state, new SkillIconManager());
			JFrame frame = new JFrame();
			frame.add(panel.getWrappedPanel());
			panel.getWrappedPanel().setPreferredSize(new Dimension(242, 700));
			panel.show(view());
			panel.onActivate();
			frame.pack();
			int scrolling = panel.getWidth();
			assertTrue(panel.getHeight() > 700);
			state.getQuery().setSearch("nothing like this");
			panel.onActivate();
			frame.validate();
			assertTrue(panel.getHeight() < 700);
			assertEquals(scrolling, panel.getWidth());
			BufferedImage image = new BufferedImage(242, 300, BufferedImage.TYPE_INT_RGB);
			Graphics2D graphics = image.createGraphics();
			panel.getWrappedPanel().printAll(graphics);
			graphics.dispose();
			try
			{
				ImageIO.write(image, "png", new File("build/panel/short.png"));
			}
			catch (IOException e)
			{
				throw new UncheckedIOException(e);
			}
			panel.close();
			frame.dispose();
		});
	}

	private static DiaryView resynced(DiaryView view)
	{
		return new DiaryView(view.isLoggedIn(), view.getAccount(), view.getRegions().stream()
			.map(region -> new DiaryView.RegionView(region.getRegion(), region.getSyncedAt() + 60_000, region.getTasks()))
			.collect(Collectors.toList()));
	}

	/** Every scroll position the panel passes through. */
	private static List<Integer> movesDuring(PanelState state, DiaryView before, DiaryView after) throws Exception
	{
		DiaryHelperPanel[] panel = new DiaryHelperPanel[1];
		JFrame[] frame = new JFrame[1];
		SwingUtilities.invokeAndWait(() ->
		{
			RuneLiteLAF.setup();
			panel[0] = new DiaryHelperPanel(state, new SkillIconManager());
			// Packed but never shown, so the layout runs as it does in the client
			frame[0] = new JFrame();
			frame[0].add(panel[0].getWrappedPanel());
			panel[0].getWrappedPanel().setPreferredSize(new Dimension(242, 500));
			frame[0].pack();
			panel[0].show(before);
			panel[0].onActivate();
		});
		settle();
		JScrollBar bar = ((JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, panel[0])).getVerticalScrollBar();
		SwingUtilities.invokeAndWait(() -> bar.setValue(300));
		settle();
		List<Integer> moves = new ArrayList<>();
		bar.addAdjustmentListener(e -> moves.add(e.getValue()));
		SwingUtilities.invokeAndWait(() -> panel[0].show(after));
		settle();
		SwingUtilities.invokeAndWait(() ->
		{
			panel[0].close();
			frame[0].dispose();
		});
		return moves;
	}

	/** Lets everything that is queued run, and whatever that queues. */
	private static void settle() throws Exception
	{
		for (int i = 0; i < 5; i++)
		{
			SwingUtilities.invokeAndWait(() ->
			{
			});
		}
	}

	private static FlatButton button(Container container, String text)
	{
		for (Component child : container.getComponents())
		{
			FlatButton found = child instanceof FlatButton && ((FlatButton) child).getText().equals(text)
				? (FlatButton) child : child instanceof Container ? button((Container) child, text) : null;
			if (found != null)
			{
				return found;
			}
		}
		return null;
	}

	@Test
	public void buttonsSwitchTabsAndStatus() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			RuneLiteLAF.setup();
			PanelState state = state();
			DiaryHelperPanel panel = new DiaryHelperPanel(state, new SkillIconManager());
			panel.show(view());
			panel.onActivate();
			button(panel, "Tasks").doClick(0);
			assertEquals(PanelState.Tab.TASKS, state.getTab());
			button(panel, "Boost").doClick(0);
			assertEquals(TaskStatus.CAN_BOOST, state.getQuery().getStatus());
			button(panel, "Clear all").doClick(0);
			assertNull(state.getQuery().getStatus());
			panel.close();
		});
	}

	@Test
	public void skills() throws Exception
	{
		PanelState state = state();
		state.setTab(PanelState.Tab.SKILLS);
		draw("skills", state, view());
	}

	@Test
	public void remembersEverything()
	{
		PanelState state = state();
		state.setTab(PanelState.Tab.TASKS);
		state.setRegionId("varrock");
		state.toggle("varrock:EASY");
		TaskQuery query = state.getQuery();
		query.setSkill(Skill.MAGIC);
		query.setHideCompleted(false);
		state.saveQuery();

		PanelState loaded = state();
		assertEquals(PanelState.Tab.TASKS, loaded.getTab());
		assertEquals("varrock", loaded.getRegionId());
		assertTrue(loaded.isExpanded("varrock:EASY"));
		assertEquals(query, loaded.getQuery());
		saved.put("panelQuery", "{not json");
		assertEquals(new TaskQuery(), state().getQuery());
	}
}
