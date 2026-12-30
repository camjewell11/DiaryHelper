package com.camjewell.diaryhelper.ui;

import com.camjewell.diaryhelper.logic.DiaryView;
import com.camjewell.diaryhelper.logic.SkillSummary;
import com.camjewell.diaryhelper.logic.TaskStatus;
import java.awt.Color;
import java.util.List;
import java.util.function.BiConsumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import net.runelite.api.Skill;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

/**
 * The next levels of each skill that open up tasks.
 */
final class SkillsView
{
	private static final int GOALS_PER_SKILL = 3;

	private SkillsView()
	{
	}

	static void build(JPanel content, DiaryView view, BiConsumer<Skill, Integer> openTasks)
	{
		if (view.getAccount() == null)
		{
			content.add(Ui.small("Log in to see which levels to train next.", Ui.MUTED, Ui.CONTENT_WIDTH));
			return;
		}
		List<SkillSummary.SkillGoals> skills = SkillSummary.of(view, GOALS_PER_SKILL);
		content.add(Ui.small(skills.isEmpty() ? "No open task needs a higher level."
			: "Next levels that open tasks need. Click one to see them.", Ui.MUTED, Ui.CONTENT_WIDTH));

		int width = Ui.CONTENT_WIDTH - 16;
		for (SkillSummary.SkillGoals skill : skills)
		{
			JPanel card = Ui.column(ColorScheme.DARKER_GRAY_COLOR);
			card.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
			card.add(Ui.text(skill.getSkill().getName() + " " + skill.getLevel(), Color.WHITE,
				FontManager.getRunescapeBoldFont(), width));
			for (SkillSummary.Goal goal : skill.getGoals())
			{
				String text = "Level " + goal.getLevel() + ": " + goal.getTasks()
					+ (goal.getTasks() == 1 ? " task" : " tasks")
					+ (goal.getReady() > 0 ? ", " + goal.getReady() + " you could then do" : "");
				JTextArea line = Ui.small(text,
					goal.getReady() > 0 ? Ui.color(TaskStatus.CAN_DO) : ColorScheme.LIGHT_GRAY_COLOR, width);
				Ui.onClick(line, () -> openTasks.accept(skill.getSkill(), goal.getLevel()));
				card.add(line);
			}
			content.add(Box.createVerticalStrut(6));
			content.add(card);
		}
	}
}
