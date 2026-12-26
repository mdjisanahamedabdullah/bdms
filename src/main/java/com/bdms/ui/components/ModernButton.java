package com.bdms.ui.components;

import com.bdms.util.ThemeManager;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Polished Modern Button with rounded corners, custom styles, and hover animations.
 */
public class ModernButton extends JButton {

    public enum Style {
        PRIMARY, SECONDARY, SUCCESS, DANGER, WARNING, OUTLINE
    }

    private final Style style;
    private boolean isHovered = false;
    private boolean isPressed = false;
    private int cornerRadius = 8;

    public ModernButton(String text) {
        this(text, Style.PRIMARY, null);
    }

    public ModernButton(String text, Style style) {
        this(text, style, null);
    }

    public ModernButton(String text, Style style, Icon icon) {
        super(text, icon);
        this.style = style;

        setFont(ThemeManager.FONT_BODY_BOLD);
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setIconTextGap(8);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setMargin(new Insets(8, 16, 8, 16));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                isHovered = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                isHovered = false;
                repaint();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                isPressed = true;
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                isPressed = false;
                repaint();
            }
        });
    }

    public void setCornerRadius(int radius) {
        this.cornerRadius = radius;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int width = getWidth();
        int height = getHeight();

        Color baseBg;
        Color hoverBg;
        Color pressBg;
        Color textColor = Color.WHITE;
        Color borderColor = null;

        switch (style) {
            case PRIMARY:
                baseBg = ThemeManager.RED_PRIMARY;
                hoverBg = ThemeManager.RED_ACCENT;
                pressBg = ThemeManager.RED_DARK;
                break;
            case SUCCESS:
                baseBg = ThemeManager.GREEN_SUCCESS;
                hoverBg = new Color(56, 142, 60);
                pressBg = new Color(27, 94, 32);
                break;
            case DANGER:
                baseBg = new Color(211, 47, 47);
                hoverBg = new Color(229, 57, 53);
                pressBg = new Color(183, 28, 28);
                break;
            case WARNING:
                baseBg = ThemeManager.ORANGE_WARNING;
                hoverBg = new Color(245, 124, 0);
                pressBg = new Color(230, 81, 0);
                break;
            case OUTLINE:
                baseBg = new Color(0, 0, 0, 0);
                hoverBg = new Color(198, 40, 40, 20);
                pressBg = new Color(198, 40, 40, 40);
                borderColor = ThemeManager.RED_PRIMARY;
                textColor = ThemeManager.RED_PRIMARY;
                break;
            case SECONDARY:
            default:
                baseBg = ThemeManager.isDarkMode() ? new Color(60, 63, 65) : new Color(238, 238, 238);
                hoverBg = ThemeManager.isDarkMode() ? new Color(75, 78, 80) : new Color(224, 224, 224);
                pressBg = ThemeManager.isDarkMode() ? new Color(50, 52, 54) : new Color(200, 200, 200);
                textColor = ThemeManager.isDarkMode() ? Color.WHITE : new Color(33, 33, 33);
                break;
        }

        if (!isEnabled()) {
            baseBg = ThemeManager.isDarkMode() ? new Color(50, 50, 50) : new Color(220, 220, 220);
            textColor = new Color(150, 150, 150);
            borderColor = null;
        }

        Color currentBg = isPressed ? pressBg : (isHovered ? hoverBg : baseBg);

        // Draw background
        g2.setColor(currentBg);
        g2.fillRoundRect(0, 0, width, height, cornerRadius, cornerRadius);

        // Draw outline border if applicable
        if (borderColor != null && isEnabled()) {
            g2.setColor(borderColor);
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRoundRect(1, 1, width - 2, height - 2, cornerRadius, cornerRadius);
        }

        setForeground(textColor);
        g2.dispose();

        super.paintComponent(g);
    }
}
