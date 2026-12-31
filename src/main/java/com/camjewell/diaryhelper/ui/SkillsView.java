package com.camjewell.diaryhelper.ui;

import com.camjewell.diaryhelper.logic.DiaryView;
import com.camjewell.diaryhelper.logic.SkillSummary;
import com.camjewell.diaryhelper.logic.TaskStatus;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.Box;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import net.runelite.api.Skill;
import net.runelite.client.game.SkillIconManager;

/**
 * The next levels of each skill that open up tasks.
 */
final class SkillsView
{
	private static final int GOALS_PER_SKILL = 3;

	private SkillsView()
	{
	}

	static void build(JPanel content, DiaryView view, SkillIconManager icons, Consumer<Skill> openTasks)
	{
		if (view.getAccount() == null)
		{
			content.add(Ui.body("Log in to see which levels to train next.", Ui.MUTED, Ui.CONTENT_WIDTH));
			return;
		}
		List<SkillSummary.SkillGoals> skills = SkillSummary.of(view, GOALS_PER_SKILL);
		content.add(Ui.body(skills.isEmpty() ? "No open task needs a higher level."
			: "The next levels your open tasks need. A level unlocks a task when nothing else is missing. "
				+ "Click a skill to see its tasks.", Ui.MUTED, Ui.CONTENT_WIDTH));

		for (SkillSummary.SkillGoals skill : skills)
		{
			Card card = Ui.card();
			JLabel name = Ui.label(skill.getSkill().getName(), Ui.TEXT, Ui.HEADING);
			name.setIcon(new ImageIcon(icons.getSkillImage(skill.getSkill(), true)));
			name.setIconTextGap(7);
			card.add(Ui.row(name, Ui.label(String.valueOf(skill.getLevel()), Ui.ACCENT, Ui.HEADING)));
			card.add(Box.createVerticalStrut(4));
			for (SkillSummary.Goal goal : skill.getGoals())
			{
				card.add(Box.createVerticalStrut(4));
				card.add(Ui.row(
					Ui.label("Level " + goal.getLevel(), Ui.TEXT, Ui.BODY),
					Ui.label(effect(goal), goal.getReady() > 0 ? Ui.color(TaskStatus.CAN_DO) : Ui.MUTED, Ui.BODY)));
			}
			Ui.onClick(card, () -> openTasks.accept(skill.getSkill()));
			content.add(Box.createVerticalStrut(Ui.GAP));
			content.add(card);
		}
	}

	/** What reaching the level does for the tasks that ask for it. */
	private static String effect(SkillSummary.Goal goal)
	{
		String tasks = goal.getTasks() == 1 ? " task" : " tasks";
		if (goal.getReady() == 0)
		{
			return goal.getTasks() + tasks + (goal.getTasks() == 1 ? " needs more" : " need more");
		}
		return "Unlocks " + (goal.getReady() < goal.getTasks() ? goal.getReady() + " of " : "") + goal.getTasks() + tasks;
	}
}
