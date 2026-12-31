package com.camjewell.diaryhelper.ui;

import com.camjewell.diaryhelper.logic.Outcome;
import com.camjewell.diaryhelper.logic.TaskStatus;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

/**
 * Colours, fonts and building blocks shared by the panel's views.
 */
final class Ui
{
	static final int CONTENT_WIDTH = PluginPanel.PANEL_WIDTH - 2 * PluginPanel.BORDER_OFFSET;
	static final int PADDING = 10;
	static final int CARD_WIDTH = CONTENT_WIDTH - 2 * PADDING;
	/** Between cards. */
	static final int GAP = 8;
	private static final int INDENT = 10;
	/** Room for letters such as W, which start slightly left of where they are drawn. */
	private static final int OVERHANG = 2;

	static final Color PAGE = ColorScheme.DARK_GRAY_COLOR;
	static final Color CARD = ColorScheme.DARKER_GRAY_COLOR;
	static final Color CARD_HOVER = new Color(0x323232);
	static final Color CONTROL = new Color(0x3A3A3A);
	static final Color CONTROL_HOVER = new Color(0x4A4A4A);
	static final Color TRACK = new Color(0x424242);
	static final Color ACCENT = ColorScheme.BRAND_ORANGE;
	static final Color TEXT = new Color(0xF0F0F0);
	static final Color MUTED = new Color(0xA8A8A8);

	static final Font TITLE = FontManager.getDefaultBoldFont().deriveFont(18f);
	static final Font HEADING = FontManager.getDefaultBoldFont().deriveFont(14f);
	static final Font BODY = FontManager.getDefaultFont().deriveFont(13f);
	static final Font BODY_BOLD = FontManager.getDefaultBoldFont().deriveFont(13f);
	static final Font SMALL = FontManager.getDefaultFont().deriveFont(11f);

	private static final Color GREEN = new Color(0x5BD075);
	private static final Color DONE = new Color(0x7FA886);
	private static final Color YELLOW = new Color(0xF2C94C);
	private static final Color RED = new Color(0xF27F6E);
	private static final Color BLUE = new Color(0x74BDF7);

	private Ui()
	{
	}

	static Color color(TaskStatus status)
	{
		if (status == null)
		{
			return ColorScheme.MEDIUM_GRAY_COLOR;
		}
		switch (status)
		{
			case COMPLETED:
				return DONE;
			case CAN_DO:
				return GREEN;
			case CAN_BOOST:
				return YELLOW;
			case NEEDS_CHECKING:
				return BLUE;
			default:
				return RED;
		}
	}

	static Color color(Outcome outcome)
	{
		switch (outcome)
		{
			case MET:
				return GREEN;
			case BOOST:
				return YELLOW;
			case UNKNOWN:
				return BLUE;
			default:
				return RED;
		}
	}

	/** One word for a status, where there is only room for that. */
	static String shortName(TaskStatus status)
	{
		switch (status)
		{
			case COMPLETED:
				return "Done";
			case CAN_DO:
				return "Now";
			case CAN_BOOST:
				return "Boost";
			case NEEDS_CHECKING:
				return "Check";
			default:
				return "Missing";
		}
	}

	/** A panel that never grows taller than its contents. */
	static class Block extends JPanel
	{
		Block()
		{
			setOpaque(false);
			setAlignmentX(Component.LEFT_ALIGNMENT);
		}

		@Override
		public Dimension getMaximumSize()
		{
			return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
		}
	}

	/** A see-through, left-aligned column. */
	static JPanel column()
	{
		return stack(new Block());
	}

	/** A rounded, padded column. */
	static Card card()
	{
		Card card = new Card(CARD, CARD_HOVER);
		card.setBorder(BorderFactory.createEmptyBorder(PADDING, PADDING, PADDING, PADDING));
		return stack(card);
	}

	private static <T extends JPanel> T stack(T panel)
	{
		panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
		return panel;
	}

	/** Something on the left, and something on the right. */
	static JPanel row(JComponent left, JComponent right)
	{
		JPanel row = new Block();
		row.setLayout(new BorderLayout(6, 0));
		row.add(left, BorderLayout.CENTER);
		if (right != null)
		{
			row.add(right, BorderLayout.EAST);
		}
		return row;
	}

	/** Equally wide cells. */
	static JPanel grid(int columns)
	{
		JPanel grid = new Block();
		grid.setLayout(new GridLayout(0, columns, 4, 4));
		return grid;
	}

	static JLabel label(String text, Color color, Font font)
	{
		JLabel label = smooth(new JLabel(text));
		label.setForeground(color);
		label.setFont(font);
		label.setAlignmentX(Component.LEFT_ALIGNMENT);
		return label;
	}

	static JLabel centered(String text, Color color, Font font)
	{
		JLabel label = label(text, color, font);
		label.setHorizontalAlignment(SwingConstants.CENTER);
		return label;
	}

	static JLabel icon(Icon icon)
	{
		return new JLabel(icon);
	}

	/** Coloured text on a faint wash of the same colour. */
	static JComponent pill(String text, Color color)
	{
		Card pill = new Card(new Color(color.getRed(), color.getGreen(), color.getBlue(), 38), null);
		pill.setLayout(new BorderLayout());
		pill.setBorder(BorderFactory.createEmptyBorder(2, 7, 2, 7));
		pill.add(label(text, color, SMALL));
		return pill;
	}

	/** Text that wraps at a fixed width, so its height is known before it is laid out. */
	static JTextArea text(String text, Color color, Font font, int width)
	{
		JTextArea area = smooth(new JTextArea(text)
		{
			@Override
			public Dimension getMaximumSize()
			{
				return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
			}

			/** The hidden text cursor asks for this on every layout, which would scroll the whole panel. */
			@Override
			public void scrollRectToVisible(Rectangle area)
			{
			}
		});
		area.setLineWrap(true);
		area.setWrapStyleWord(true);
		area.setEditable(false);
		area.setFocusable(false);
		area.setHighlighter(null);
		area.setOpaque(false);
		area.setBorder(BorderFactory.createEmptyBorder(1, OVERHANG, 2, 0));
		area.setForeground(color);
		area.setFont(font);
		area.setCursor(null);
		area.setAlignmentX(Component.LEFT_ALIGNMENT);
		area.setSize(width, Short.MAX_VALUE);
		area.setPreferredSize(new Dimension(width, area.getPreferredSize().height));
		return area;
	}

	static JTextArea body(String text, Color color, int width)
	{
		return text(text, color, BODY, width);
	}

	/** A list entry: wrapped lines stay clear of the marker. */
	static JComponent entry(String marker, String text, Color color, int width)
	{
		JLabel label = label(marker, color, BODY);
		label.setVerticalAlignment(SwingConstants.TOP);
		label.setBorder(BorderFactory.createEmptyBorder(1, 0, 0, 0));
		int indent = Math.max(INDENT, label.getPreferredSize().width + 4);
		label.setPreferredSize(new Dimension(indent, label.getPreferredSize().height));
		JPanel entry = new Block();
		entry.setLayout(new BorderLayout());
		entry.add(label, BorderLayout.WEST);
		entry.add(body(text, color, width - indent), BorderLayout.CENTER);
		return entry;
	}

	static JComponent bullet(String text, Color color, int width)
	{
		return entry("\u2022", text, color, width);
	}

	/** Small text under a bullet, in line with the bullet's text. */
	static JComponent detail(String text)
	{
		JPanel detail = new Block();
		detail.setLayout(new BorderLayout());
		detail.setBorder(BorderFactory.createEmptyBorder(0, INDENT, 0, 0));
		detail.add(small(text, MUTED, CARD_WIDTH - INDENT));
		return detail;
	}

	static JTextArea small(String text, Color color, int width)
	{
		return text(text, color, SMALL, width);
	}

	static <T extends JComponent> T smooth(T component)
	{
		component.putClientProperty(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		return component;
	}

	/** Makes a whole card clickable. */
	static void onClick(Card card, Runnable action)
	{
		onClick(card, card, action);
	}

	/** Makes a component and everything in it clickable, and lights up the card it belongs to. */
	static void onClick(JComponent component, Card card, Runnable action)
	{
		listen(component, new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
				if (SwingUtilities.isLeftMouseButton(e))
				{
					action.run();
				}
			}

			@Override
			public void mouseEntered(MouseEvent e)
			{
				card.setHovered(true);
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				// Moving onto a child also counts as leaving
				card.setHovered(component.contains(
					SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), component)));
			}
		});
	}

	private static void listen(Component component, MouseAdapter listener)
	{
		component.addMouseListener(listener);
		component.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		if (component instanceof Container)
		{
			for (Component child : ((Container) component).getComponents())
			{
				listen(child, listener);
			}
		}
	}
}
