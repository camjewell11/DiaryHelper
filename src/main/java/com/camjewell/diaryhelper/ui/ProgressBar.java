package com.camjewell.diaryhelper.ui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;
import lombok.Value;

/**
 * A thin bar with one or more coloured parts, from left to right.
 */
class ProgressBar extends JComponent
{
	private final long total;
	private final int height;
	private final List<Part> parts = new ArrayList<>();

	@Value
	private static class Part
	{
		long amount;
		Color color;
	}

	ProgressBar(long total, int height)
	{
		this.total = total;
		this.height = height;
		setAlignmentX(Component.LEFT_ALIGNMENT);
	}

	ProgressBar part(long amount, Color color)
	{
		parts.add(new Part(amount, color));
		return this;
	}

	@Override
	public Dimension getPreferredSize()
	{
		return new Dimension(0, height);
	}

	@Override
	public Dimension getMaximumSize()
	{
		return new Dimension(Integer.MAX_VALUE, height);
	}

	@Override
	protected void paintComponent(Graphics graphics)
	{
		Graphics2D g = (Graphics2D) graphics.create();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		RoundRectangle2D shape = new RoundRectangle2D.Float(0, 0, getWidth(), height, height, height);
		g.setColor(Ui.TRACK);
		g.fill(shape);
		double from = 0;
		for (Part part : parts)
		{
			double width = total == 0 ? 0 : (double) getWidth() * part.getAmount() / total;
			Area area = new Area(shape);
			area.intersect(new Area(new Rectangle2D.Double(from, 0, width, height)));
			g.setColor(part.getColor());
			g.fill(area);
			from += width;
		}
		g.dispose();
	}
}
