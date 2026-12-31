package com.camjewell.diaryhelper.ui;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;

/**
 * A rounded button. A selected one is outlined in the accent colour.
 */
class FlatButton extends JButton
{
	private static final int ARC = 10;
	private static final int HEIGHT = 28;

	private final boolean chosen;

	FlatButton(String text, Icon icon, boolean chosen, Runnable action)
	{
		super(text, icon);
		this.chosen = chosen;
		Ui.smooth(this);
		setFont(chosen ? Ui.BODY_BOLD : Ui.BODY);
		setForeground(Ui.TEXT);
		setIconTextGap(5);
		setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
		setContentAreaFilled(false);
		setBorderPainted(false);
		setFocusPainted(false);
		setOpaque(false);
		setRolloverEnabled(true);
		// Clicking shouldn't take the keyboard away from the game
		setRequestFocusEnabled(false);
		setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		setAlignmentX(Component.LEFT_ALIGNMENT);
		addActionListener(e -> action.run());
	}

	@Override
	public Dimension getPreferredSize()
	{
		return new Dimension(super.getPreferredSize().width, HEIGHT);
	}

	@Override
	public Dimension getMaximumSize()
	{
		return new Dimension(Integer.MAX_VALUE, HEIGHT);
	}

	@Override
	protected void paintComponent(Graphics graphics)
	{
		Graphics2D g = (Graphics2D) graphics.create();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setColor(getModel().isRollover() ? Ui.CONTROL_HOVER : Ui.CONTROL);
		g.fillRoundRect(0, 0, getWidth(), getHeight(), ARC, ARC);
		if (chosen || isFocusOwner())
		{
			g.setColor(Ui.ACCENT);
			g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, ARC, ARC);
		}
		g.dispose();
		super.paintComponent(graphics);
	}
}
