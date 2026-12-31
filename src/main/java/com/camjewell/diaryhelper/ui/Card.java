package com.camjewell.diaryhelper.ui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/**
 * A panel with rounded corners. It can light up under the mouse and have a coloured edge.
 */
class Card extends Ui.Block
{
	private static final int ARC = 10;
	static final int EDGE = 4;

	private final Color fill;
	private final Color hover;
	private Color edge;
	private boolean hovered;

	/** @param hover the colour under the mouse, or null to stay the same */
	Card(Color fill, Color hover)
	{
		this.fill = fill;
		this.hover = hover;
	}

	void setEdge(Color edge)
	{
		this.edge = edge;
	}

	void setHovered(boolean hovered)
	{
		if (this.hovered != hovered)
		{
			this.hovered = hovered;
			repaint();
		}
	}

	@Override
	protected void paintComponent(Graphics graphics)
	{
		Graphics2D g = (Graphics2D) graphics.create();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		RoundRectangle2D shape = new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), ARC, ARC);
		Color background = hovered && hover != null ? hover : fill;
		if (edge == null)
		{
			g.setColor(background);
			g.fill(shape);
		}
		else
		{
			g.setColor(edge);
			g.fill(shape);
			g.setColor(background);
			g.clipRect(EDGE, 0, getWidth() - EDGE, getHeight());
			g.fill(shape);
		}
		g.dispose();
	}
}
