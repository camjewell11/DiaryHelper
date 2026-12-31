package com.camjewell.diaryhelper.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import javax.swing.Icon;

/**
 * Small drawn icons, so they match the text's size and colour.
 */
final class Glyph implements Icon
{
	private static final int SIZE = 10;

	private enum Shape
	{
		DOT,
		LEFT,
		RIGHT,
		DOWN
	}

	private final Shape shape;
	private final Color color;

	private Glyph(Shape shape, Color color)
	{
		this.shape = shape;
		this.color = color;
	}

	static Glyph dot(Color color)
	{
		return new Glyph(Shape.DOT, color);
	}

	static Glyph back()
	{
		return new Glyph(Shape.LEFT, Ui.TEXT);
	}

	/** Points down when open, and right when closed. */
	static Glyph chevron(boolean open)
	{
		return new Glyph(open ? Shape.DOWN : Shape.RIGHT, Ui.MUTED);
	}

	@Override
	public void paintIcon(Component component, Graphics graphics, int x, int y)
	{
		Graphics2D g = (Graphics2D) graphics.create();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		g.setColor(color);
		g.translate(x + SIZE / 2.0, y + SIZE / 2.0);
		if (shape == Shape.DOT)
		{
			g.fill(new Ellipse2D.Double(-3, -3, 6, 6));
		}
		else
		{
			g.rotate(shape == Shape.DOWN ? Math.PI / 2 : shape == Shape.LEFT ? Math.PI : 0);
			Path2D path = new Path2D.Double();
			path.moveTo(-1.8, -3.8);
			path.lineTo(2, 0);
			path.lineTo(-1.8, 3.8);
			g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g.draw(path);
		}
		g.dispose();
	}

	@Override
	public int getIconWidth()
	{
		return SIZE;
	}

	@Override
	public int getIconHeight()
	{
		return SIZE;
	}
}
