package com.bdms.ui.components;

import com.bdms.util.ThemeManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Capsule status badge for visual indicators (Eligible, Ineligible, Critical, etc.).
 */
public class StatusBadge extends JPanel {

    private String text;
    private Color bgColor;
    private Color fgColor;

    public StatusBadge(String text, Color bgColor, Color fgColor) {
        this.text = text;
        this.bgColor = bgColor;
        this.fgColor = fgColor;

        setOpaque(false);
        setBorder(new EmptyBorder(4, 10, 4, 10));
    }

    public void setStatus(String text, Color bgColor, Color fgColor) {
        this.text = text;
        this.bgColor = bgColor;
        this.fgColor = fgColor;
        repaint();
    }

    public static StatusBadge eligible(String text) {
        return new StatusBadge(text, ThemeManager.GREEN_LIGHT, ThemeManager.GREEN_SUCCESS);
    }

    public static StatusBadge waiting(String text) {
        return new StatusBadge(text, ThemeManager.ORANGE_LIGHT, ThemeManager.ORANGE_WARNING);
    }

    public static StatusBadge unavailable(String text) {
        return new StatusBadge(text, ThemeManager.RED_SOFT, ThemeManager.RED_PRIMARY);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        // Capsule background
        g2.setColor(bgColor != null ? bgColor : new Color(240, 240, 240));
        g2.fillRoundRect(0, 0, w, h, h, h);

        // Border outline
        if (fgColor != null) {
            g2.setColor(new Color(fgColor.getRed(), fgColor.getGreen(), fgColor.getBlue(), 80));
            g2.setStroke(new BasicStroke(1.0f));
            g2.drawRoundRect(0, 0, w - 1, h - 1, h, h);
        }

        // Text
        g2.setFont(ThemeManager.FONT_BADGE);
        g2.setColor(fgColor != null ? fgColor : Color.DARK_GRAY);

        FontMetrics fm = g2.getFontMetrics();
        int strW = fm.stringWidth(text);
        int strH = fm.getAscent();
        int tx = (w - strW) / 2;
        int ty = (h + strH) / 2 - 2;

        g2.drawString(text, tx, ty);
        g2.dispose();
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(ThemeManager.FONT_BADGE);
        int w = fm.stringWidth(text) + 20;
        int h = fm.getHeight() + 8;
        return new Dimension(Math.max(70, w), Math.max(24, h));
    }
}
