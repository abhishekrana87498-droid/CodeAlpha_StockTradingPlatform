package com.codealpha.stocktrading.view;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Colour palette and Look-and-Feel setup in one place.
 * <p>
 * Standard Swing components get their colours from FlatLaf (see the two {@code .properties}
 * files in resources/.../themes). Our custom painted components (cards, charts) ask this class
 * for colours every time they paint, so they follow the dark/light switch automatically.
 */
public final class Theme {

    public static final Color INDIGO = new Color(0x7C8CFF);
    public static final Color BLUE = new Color(0x3B82F6);
    public static final Color EMERALD = new Color(0x10B981);
    public static final Color AMBER = new Color(0xF59E0B);
    public static final Color VIOLET = new Color(0x8B5CF6);
    public static final Color RED = new Color(0xEF4444);

    private static boolean dark = true;

    private Theme() {
    }

    /** Call once, before any Swing component is created. */
    public static void install() {
        FlatLaf.registerCustomDefaultsSource("com.codealpha.stocktrading.themes");

        UIManager.put("defaultFont", pickFont());
        UIManager.put("Button.arc", 10);
        UIManager.put("Component.arc", 10);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("ScrollBar.showButtons", false);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        UIManager.put("ScrollBar.width", 12);
        UIManager.put("Table.rowHeight", 34);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.intercellSpacing", new Dimension(0, 1));
        UIManager.put("TableHeader.height", 38);
    }

    /** Switches the whole application to the dark or light theme. */
    public static boolean apply(boolean darkMode) {
        dark = darkMode;
        return darkMode ? FlatDarkLaf.setup() : FlatLightLaf.setup();
    }

    public static boolean isDark() {
        return dark;
    }

    // ------------------------------------------------------------------ colours

    public static Color surface() {
        return dark ? new Color(0x131A2E) : Color.WHITE;
    }

    public static Color border() {
        return dark ? new Color(0x1F2A44) : new Color(0xE2E8F0);
    }

    /** Background of the left navigation bar. */
    public static Color sidebar() {
        return dark ? new Color(0x0E1426) : Color.WHITE;
    }

    /** Fill of the selected navigation item. */
    public static Color navSelected() {
        return dark ? new Color(0x1E2850) : new Color(0xE0E7FF);
    }

    /** Text colour of the selected navigation item. */
    public static Color navSelectedText() {
        return dark ? new Color(0xD5DCFF) : new Color(0x3730A3);
    }

    public static Color track() {
        return dark ? new Color(0x2A3757) : new Color(0xE2E8F0);
    }

    public static Color textPrimary() {
        return dark ? new Color(0xF1F5F9) : new Color(0x0F172A);
    }

    public static Color textSecondary() {
        return dark ? new Color(0x9AA6C3) : new Color(0x64748B);
    }

    /** Green used for gains. */
    public static Color gain() {
        return dark ? new Color(0x34D399) : new Color(0x16A34A);
    }

    /** Red used for losses. */
    public static Color loss() {
        return dark ? new Color(0xFB7185) : new Color(0xDC2626);
    }

    /** Gain colour for positive, loss colour for negative, neutral text colour for zero. */
    public static Color pnlColor(int signum) {
        if (signum > 0) {
            return gain();
        }
        if (signum < 0) {
            return loss();
        }
        return textSecondary();
    }

    // -------------------------------------------------------------------- fonts

    private static Font pickFont() {
        Set<String> installed = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String family : new String[]{"Inter", "Segoe UI", "SF Pro Text", "Roboto", "Helvetica Neue", "Noto Sans"}) {
            if (installed.contains(family)) {
                return new Font(family, Font.PLAIN, 13);
            }
        }
        return new Font(Font.SANS_SERIF, Font.PLAIN, 13);
    }
}
