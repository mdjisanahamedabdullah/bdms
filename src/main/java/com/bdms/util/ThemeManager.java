package com.bdms.util;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import javax.swing.plaf.FontUIResource;
import java.awt.*;

/**
 * Manages modern UI styling, fonts, and theme toggling (Light / Dark).
 */
public class ThemeManager {

    // Modern Medical / Blood Donation Color Palette
    public static final Color RED_PRIMARY      = new Color(198, 40, 40);   // Deep Crimson #C62828
    public static final Color RED_DARK         = new Color(183, 28, 28);   // #B71C1C
    public static final Color RED_ACCENT       = new Color(229, 57, 53);   // Vibrant Red #E53935
    public static final Color RED_SOFT         = new Color(255, 235, 238); // Very light crimson tint
    public static final Color GREEN_SUCCESS    = new Color(46, 125, 50);   // #2E7D32
    public static final Color GREEN_LIGHT      = new Color(232, 245, 233); // Soft green
    public static final Color ORANGE_WARNING   = new Color(239, 108, 0);   // #EF6C00
    public static final Color ORANGE_LIGHT     = new Color(255, 243, 224); // Soft orange
    public static final Color BLUE_INFO        = new Color(21, 101, 192);  // #1565C0
    public static final Color BLUE_LIGHT       = new Color(227, 242, 253); // Soft blue
    public static final Color GRAY_BORDER      = new Color(226, 232, 240); // Slate 200
    public static final Color GRAY_MUTED       = new Color(100, 116, 139); // Slate 500
    public static final Color TEXT_PRIMARY     = new Color(15, 23, 42);    // Slate 900

    private static final String UI_FONT_FAMILY = resolveModernFontFamily();

    // Modern Human-Crafted Typography Scale
    public static final Font FONT_HEADER_LARGE = new Font(UI_FONT_FAMILY, Font.BOLD, 24);
    public static final Font FONT_HEADER       = new Font(UI_FONT_FAMILY, Font.BOLD, 18);
    public static final Font FONT_SUBHEADER    = new Font(UI_FONT_FAMILY, Font.BOLD, 15);
    public static final Font FONT_BODY_BOLD    = new Font(UI_FONT_FAMILY, Font.BOLD, 13);
    public static final Font FONT_BODY         = new Font(UI_FONT_FAMILY, Font.PLAIN, 13);
    public static final Font FONT_SMALL        = new Font(UI_FONT_FAMILY, Font.PLAIN, 12);
    public static final Font FONT_BADGE        = new Font(UI_FONT_FAMILY, Font.BOLD, 11);

    private static String resolveModernFontFamily() {
        String[] preferred = {"Segoe UI Variable Text", "Inter", "Plus Jakarta Sans", "Segoe UI", "SansSerif"};
        String[] available = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String candidate : preferred) {
            for (String f : available) {
                if (f.equalsIgnoreCase(candidate)) {
                    return f;
                }
            }
        }
        return "Segoe UI";
    }

    private static boolean isDarkMode = false;

    /**
     * Initializes the default modern look and feel.
     */
    public static void setup() {
        try {
            // Apply high DPI settings
            System.setProperty("sun.java2d.uiScale.enabled", "true");

            // Customize FlatLaf properties for modern UI
            UIManager.put("defaultFont", new FontUIResource(FONT_BODY));
            UIManager.put("Button.arc", 10);
            UIManager.put("Component.arc", 10);
            UIManager.put("ProgressBar.arc", 10);
            UIManager.put("TextComponent.arc", 10);
            UIManager.put("Component.focusWidth", 1);
            UIManager.put("ScrollBar.showButtons", false);
            UIManager.put("ScrollBar.width", 10);
            UIManager.put("Table.rowHeight", 38);
            UIManager.put("Table.showHorizontalLines", true);
            UIManager.put("Table.showVerticalLines", false);
            UIManager.put("Table.intercellSpacing", new Dimension(0, 1));
            UIManager.put("TableHeader.font", new FontUIResource(FONT_BODY_BOLD));
            UIManager.put("TableHeader.height", 36);

            FlatLightLaf.setup();
            isDarkMode = false;
        } catch (Exception e) {
            System.err.println("[ThemeManager] Fallback to system LookAndFeel: " + e.getMessage());
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}
        }
    }

    /**
     * Toggles between Light and Dark mode dynamically.
     */
    public static void toggleTheme(JFrame targetFrame) {
        try {
            if (isDarkMode) {
                FlatLightLaf.setup();
                isDarkMode = false;
            } else {
                FlatDarkLaf.setup();
                isDarkMode = true;
            }
            FlatLaf.updateUI();
            if (targetFrame != null) {
                SwingUtilities.updateComponentTreeUI(targetFrame);
            }
        } catch (Exception e) {
            System.err.println("[ThemeManager] Failed to toggle theme: " + e.getMessage());
        }
    }

    public static boolean isDarkMode() {
        return isDarkMode;
    }
}
