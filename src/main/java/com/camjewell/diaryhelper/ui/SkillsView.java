package com.camjewell.diaryhelper.ui;

import com.camjewell.diaryhelper.logic.DiaryView;
import com.camjewell.diaryhelper.logic.Evaluation;
import com.camjewell.diaryhelper.logic.SkillSummary;
import com.camjewell.diaryhelper.logic.TaskStatus;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import javax.swing.Box;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import net.runelite.api.Skill;
import net.runelite.client.game.SkillIconManager;

/**
 * The next levels of each skill that open tasks need, with those tasks.
 */
final class SkillsView
{
	private static final int GOALS_PER_SKILL = 3;
	private static final int TASKS_PER_GOAL = 3;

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
			: "The tasks each skill is holding back. Green ones need nothing but that level. "
				+ "Click a skill to see all its tasks.", Ui.MUTED, Ui.CONTENT_WIDTH));

		for (SkillSummary.SkillGoals skill : skills)
		{
			Card card = Ui.card();
			JLabel name = Ui.label(skill.getSkill().getName(), Ui.TEXT, Ui.HEADING);
			name.setIcon(new ImageIcon(icons.getSkillImage(skill.getSkill(), true)));
			name.setIconTextGap(7);
			card.add(Ui.row(name, Ui.label(String.valueOf(skill.getLevel()), Ui.ACCENT, Ui.HEADING)));
			for (SkillSummary.Goal goal : skill.getGoals())
			{
				goal(card, goal);
			}
			Ui.onClick(card, () -> openTasks.accept(skill.getSkill()));
			content.add(Box.createVerticalStrut(Ui.GAP));
			content.add(card);
		}
	}

	private static void goal(Card card, SkillSummary.Goal goal)
	{
		card.add(Box.createVerticalStrut(8));
		card.add(Ui.text("At level " + goal.getLevel(), Ui.MUTED, Ui.BODY_BOLD, Ui.CARD_WIDTH));
		List<SkillSummary.GoalTask> tasks = goal.getTasks();
		for (SkillSummary.GoalTask task : tasks.subList(0, Math.min(TASKS_PER_GOAL, tasks.size())))
		{
			boolean ready = task.getAlsoNeeds().isEmpty();
			card.add(Ui.bullet(task.getTask().getText(), ready ? Ui.color(TaskStatus.CAN_DO) : Ui.TEXT, Ui.CARD_WIDTH));
			card.add(Ui.detail(task.getRegion().getName() + ", " + task.getTask().getTier().getDisplayName()));
			if (!ready)
			{
				card.add(Ui.detail("Also needs: " + task.getAlsoNeeds().stream().map(Evaluation.Problem::getText)
					.collect(Collectors.joining(", "))));
			}
			card.add(Box.createVerticalStrut(3));
		}
		if (tasks.size() > TASKS_PER_GOAL)
		{
			card.add(Ui.detail("and " + (tasks.size() - TASKS_PER_GOAL) + " more"));
		}
	}
}
