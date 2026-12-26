package com.bdms.ui.components;

import com.bdms.util.ThemeManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Dashboard Stat Card displaying a key metric with title, value, icon, and accent color.
 */
public class StatCard extends CardPanel {

    private final JLabel lblValue;
    private final JLabel lblTitle;
    private final JLabel lblSubtitle;
    private final Color accentColor;

    public StatCard(String title, String initialValue, String subtitle, Icon icon, Color accentColor) {
        super(18);
        this.accentColor = accentColor;

        setLayout(new BorderLayout(12, 8));

        // Top Row: Title + Icon
        JPanel topPanel = new JPanel(new BorderLayout(8, 0));
        topPanel.setOpaque(false);

        lblTitle = new JLabel(title);
        lblTitle.setFont(ThemeManager.FONT_BADGE);
        lblTitle.setForeground(ThemeManager.isDarkMode() ? new Color(200, 200, 200) : new Color(100, 116, 139));

        JLabel lblIcon = new JLabel(icon);
        topPanel.add(lblTitle, BorderLayout.WEST);
        topPanel.add(lblIcon, BorderLayout.EAST);

        // Center: Big Value
        lblValue = new JLabel(initialValue);
        lblValue.setFont(new Font("Segoe UI", Font.BOLD, 28));
        lblValue.setForeground(accentColor);

        // Bottom: Subtitle / context
        lblSubtitle = new JLabel(subtitle);
        lblSubtitle.setFont(ThemeManager.FONT_SMALL);
        lblSubtitle.setForeground(ThemeManager.GRAY_MUTED);

        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setOpaque(false);
        contentPanel.add(lblValue);
        contentPanel.add(Box.createVerticalStrut(4));
        contentPanel.add(lblSubtitle);

        add(topPanel, BorderLayout.NORTH);
        add(contentPanel, BorderLayout.CENTER);

        // Left accent indicator bar
        setBorder(new EmptyBorder(16, 20, 16, 16));
    }

    public void setValue(String value) {
        lblValue.setText(value);
        repaint();
    }

    public void setSubtitle(String subtitle) {
        lblSubtitle.setText(subtitle);
        lblSubtitle.setToolTipText(subtitle);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        // Draw left colored accent bar
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(accentColor);
        g2.fillRoundRect(0, 8, 4, getHeight() - 16, 4, 4);
        g2.dispose();
    }
}
