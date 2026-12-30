package com.camjewell.diaryhelper.ui;

import com.camjewell.diaryhelper.logic.Outcome;
import com.camjewell.diaryhelper.logic.TaskStatus;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

/**
 * Building blocks shared by the panel's views.
 */
final class Ui
{
	static final int CONTENT_WIDTH = PluginPanel.PANEL_WIDTH - 2 * PluginPanel.BORDER_OFFSET;
	static final Color MUTED = ColorScheme.LIGHT_GRAY_COLOR;

	private static final Color GREEN = new Color(0x4CD964);
	private static final Color DONE = new Color(0x6F9E76);
	private static final Color YELLOW = new Color(0xF2C94C);
	private static final Color RED = new Color(0xF2705E);
	private static final Color BLUE = new Color(0x6CB8F5);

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

	/** A left-aligned column that never grows taller than its contents. */
	static JPanel column(Color background)
	{
		JPanel panel = new JPanel()
		{
			@Override
			public Dimension getMaximumSize()
			{
				return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
			}
		};
		panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
		panel.setBackground(background);
		panel.setAlignmentX(Component.LEFT_ALIGNMENT);
		return panel;
	}

	/** Text that wraps at a fixed width, so its height is known before it is laid out. */
	static JTextArea text(String text, Color color, Font font, int width)
	{
		JTextArea area = new JTextArea(text)
		{
			@Override
			public Dimension getMaximumSize()
			{
				return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
			}
		};
		area.setLineWrap(true);
		area.setWrapStyleWord(true);
		area.setEditable(false);
		area.setFocusable(false);
		area.setHighlighter(null);
		area.setOpaque(false);
		area.setBorder(BorderFactory.createEmptyBorder(1, 0, 1, 0));
		area.setForeground(color);
		area.setFont(font);
		area.setCursor(null);
		area.setAlignmentX(Component.LEFT_ALIGNMENT);
		area.setSize(width, Short.MAX_VALUE);
		area.setPreferredSize(new Dimension(width, area.getPreferredSize().height));
		return area;
	}

	static JTextArea small(String text, Color color, int width)
	{
		return text(text, color, FontManager.getRunescapeSmallFont(), width);
	}

	/** Makes a component and everything in it clickable. */
	static void onClick(JComponent component, Runnable action)
	{
		MouseAdapter listener = new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
				if (SwingUtilities.isLeftMouseButton(e))
				{
					action.run();
				}
			}
		};
		listen(component, listener);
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
