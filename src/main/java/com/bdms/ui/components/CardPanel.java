package com.bdms.ui.components;

import com.bdms.util.ThemeManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Modern Card Container with rounded corners and subtle border.
 */
public class CardPanel extends JPanel {

    private int cornerRadius = 12;
    private Color customBackground = null;
    private boolean drawBorder = true;

    public CardPanel() {
        this(16);
    }

    public CardPanel(int padding) {
        setLayout(new BorderLayout());
        setOpaque(false);
        setBorder(new EmptyBorder(padding, padding, padding, padding));
    }

    public void setCornerRadius(int radius) {
        this.cornerRadius = radius;
        repaint();
    }

    public void setCustomBackground(Color color) {
        this.customBackground = color;
        repaint();
    }

    public void setDrawBorder(boolean drawBorder) {
        this.drawBorder = drawBorder;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int width = getWidth();
        int height = getHeight();

        Color bg = customBackground;
        if (bg == null) {
            bg = ThemeManager.isDarkMode() ? new Color(43, 45, 48) : Color.WHITE;
        }

        g2.setColor(bg);
        g2.fillRoundRect(0, 0, width - 1, height - 1, cornerRadius, cornerRadius);

        if (drawBorder) {
            Color border = ThemeManager.isDarkMode() ? new Color(60, 63, 65) : ThemeManager.GRAY_BORDER;
            g2.setColor(border);
            g2.setStroke(new BasicStroke(1.0f));
            g2.drawRoundRect(0, 0, width - 1, height - 1, cornerRadius, cornerRadius);
        }

        g2.dispose();
        super.paintComponent(g);
    }
}
