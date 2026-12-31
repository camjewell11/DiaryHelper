package com.camjewell.diaryhelper.ui;

import com.camjewell.diaryhelper.data.DiaryTask;
import com.camjewell.diaryhelper.logic.AccountSnapshot;
import com.camjewell.diaryhelper.logic.DiaryView;
import com.camjewell.diaryhelper.logic.Evaluation;
import com.camjewell.diaryhelper.logic.TaskStatus;
import java.awt.Color;
import java.awt.FlowLayout;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JPanel;

/**
 * One task with its status and what is missing. Clicking it shows the details.
 */
final class TaskRow
{
	private static final int TEXT_WIDTH = Ui.CARD_WIDTH - Card.EDGE;

	private TaskRow()
	{
	}

	/**
	 * @param source where the task is from, or empty when that is already clear
	 */
	static JPanel build(DiaryView.TaskView view, String source, AccountSnapshot account, boolean synced,
		PanelState state, Consumer<String> toggle)
	{
		DiaryTask task = view.getTask();
		TaskStatus status = view.getStatus();
		boolean completed = status == TaskStatus.COMPLETED;
		boolean expanded = state.isExpanded(task.getId());
		Color color = Ui.color(status);

		Card row = Ui.card();
		row.setEdge(color);
		row.setBorder(BorderFactory.createEmptyBorder(Ui.PADDING, Ui.PADDING + Card.EDGE, Ui.PADDING, Ui.PADDING));

		JPanel top = Ui.column();
		if (!source.isEmpty())
		{
			top.add(Ui.small(source, Ui.MUTED, TEXT_WIDTH));
		}
		top.add(Ui.body(task.getText(), completed ? Ui.MUTED : Ui.TEXT, TEXT_WIDTH));
		top.add(Box.createVerticalStrut(5));
		String statusText = status != null ? status.getDisplayName() : synced ? "Log in to check" : "Not synced";
		JPanel pill = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		pill.setOpaque(false);
		pill.add(Ui.pill(statusText, status == null ? Ui.MUTED : color));
		top.add(Ui.row(pill, Ui.icon(Glyph.chevron(expanded))));
		if (status != null && !completed && view.getEvaluation() != null
			&& !view.getEvaluation().getProblems().isEmpty())
		{
			top.add(Box.createVerticalStrut(5));
			for (Evaluation.Problem problem : view.getEvaluation().getProblems())
			{
				top.add(Ui.bullet(problem.getText(), Ui.color(problem.getOutcome()), TEXT_WIDTH));
			}
		}
		Ui.onClick(top, row, () -> toggle.accept(task.getId()));
		row.add(top);

		if (expanded)
		{
			TaskDetails.build(row, task, completed, account, TEXT_WIDTH);
		}
		return row;
	}
}
