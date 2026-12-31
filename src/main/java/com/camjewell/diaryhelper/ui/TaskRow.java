package com.camjewell.diaryhelper.ui;

import com.camjewell.diaryhelper.data.DiaryTask;
import com.camjewell.diaryhelper.logic.AccountSnapshot;
import com.camjewell.diaryhelper.logic.DiaryView;
import com.camjewell.diaryhelper.logic.Evaluation;
import com.camjewell.diaryhelper.logic.TaskStatus;
import java.awt.Color;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import net.runelite.client.ui.ColorScheme;

/**
 * One task with its status and what is missing. Clicking it shows the details.
 */
final class TaskRow
{
	static final int STATUS_BAR = 3;
	static final int PADDING = 6;
	static final int TEXT_WIDTH = Ui.CONTENT_WIDTH - STATUS_BAR - 2 * PADDING;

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
		Color color = Ui.color(status);

		JPanel row = Ui.column(ColorScheme.DARKER_GRAY_COLOR);
		row.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createMatteBorder(0, STATUS_BAR, 0, 0, color),
			BorderFactory.createEmptyBorder(4, PADDING, 4, PADDING)));

		JPanel top = Ui.column(ColorScheme.DARKER_GRAY_COLOR);
		if (!source.isEmpty())
		{
			top.add(Ui.small(source, Ui.MUTED, TEXT_WIDTH));
		}
		top.add(Ui.small(task.getText(), status == TaskStatus.COMPLETED ? Ui.MUTED : Color.WHITE, TEXT_WIDTH));
		String statusText = status != null ? status.getDisplayName() : synced ? "Log in to check" : "Not synced";
		top.add(Ui.small(statusText, status == null ? Ui.MUTED : color, TEXT_WIDTH));
		if (status != null && status != TaskStatus.COMPLETED && view.getEvaluation() != null)
		{
			for (Evaluation.Problem problem : view.getEvaluation().getProblems())
			{
				top.add(Ui.small("- " + problem.getText(), Ui.color(problem.getOutcome()), TEXT_WIDTH));
			}
		}
		Ui.onClick(top, () -> toggle.accept(task.getId()));
		row.add(top);

		if (state.isExpanded(task.getId()))
		{
			TaskDetails.build(row, task, status == TaskStatus.COMPLETED, account, TEXT_WIDTH);
		}
		return row;
	}
}
