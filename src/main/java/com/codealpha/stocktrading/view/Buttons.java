package com.codealpha.stocktrading.view;

import javax.swing.JButton;
import javax.swing.JToggleButton;
import java.awt.event.ActionListener;
import java.awt.event.ItemEvent;

/** Factory for the button styles used across the app. */
public final class Buttons {

    private static final String SELECTED_TAB_STYLE =
            "background: #6366F1; foreground: #FFFFFF; selectedBackground: #6366F1; selectedForeground: #FFFFFF";

    private Buttons() {
    }

    /** Filled accent button for the main action of a screen. */
    public static JButton primary(String text, ActionListener action) {
        JButton button = create(text, action);
        applyStyle(button, "background: #6366F1; foreground: #FFFFFF; "
                + "hoverBackground: #4F46E5; pressedBackground: #4338CA");
        return button;
    }

    /** Green filled button used for BUY. */
    public static JButton buy(String text, ActionListener action) {
        JButton button = create(text, action);
        applyStyle(button, "background: #10B981; foreground: #FFFFFF; "
                + "hoverBackground: #059669; pressedBackground: #047857");
        return button;
    }

    /** Red filled button used for SELL. */
    public static JButton sell(String text, ActionListener action) {
        JButton button = create(text, action);
        applyStyle(button, "background: #EF4444; foreground: #FFFFFF; "
                + "hoverBackground: #DC2626; pressedBackground: #B91C1C");
        return button;
    }

    /** Turns an existing button green (used when the order ticket switches to BUY). */
    public static void styleBuy(javax.swing.AbstractButton button) {
        applyStyle(button, "background: #10B981; foreground: #FFFFFF; "
                + "hoverBackground: #059669; pressedBackground: #047857");
    }

    /** Turns an existing button red (used when the order ticket switches to SELL). */
    public static void styleSell(javax.swing.AbstractButton button) {
        applyStyle(button, "background: #EF4444; foreground: #FFFFFF; "
                + "hoverBackground: #DC2626; pressedBackground: #B91C1C");
    }

    /** Removes any special style, the button looks neutral again. */
    public static void styleNeutral(javax.swing.AbstractButton button) {
        applyStyle(button, "");
    }

    /** Neutral button for normal actions. */
    public static JButton secondary(String text, ActionListener action) {
        return create(text, action);
    }

    /** Red text button for destructive actions such as reset. */
    public static JButton danger(String text, ActionListener action) {
        JButton button = create(text, action);
        applyStyle(button, "foreground: #EF4444");
        return button;
    }

    /** Toggle button used as a tab header; the selected tab is filled with the accent colour. */
    public static JToggleButton tab(String text) {
        JToggleButton button = new JToggleButton(text);
        button.setFocusable(false);
        button.addItemListener(e -> applyTabStyle(button, e.getStateChange() == ItemEvent.SELECTED));
        return button;
    }

    private static void applyTabStyle(JToggleButton button, boolean selected) {
        applyStyle(button, selected ? SELECTED_TAB_STYLE : "");
    }

    private static JButton create(String text, ActionListener action) {
        JButton button = new JButton(text);
        button.setFocusable(false);
        button.addActionListener(action);
        return button;
    }

    /**
     * Applies a FlatLaf inline style. If a style key is not understood by the FlatLaf version in
     * use, the button simply keeps its default look instead of breaking the whole window.
     */
    private static void applyStyle(javax.swing.AbstractButton button, String style) {
        try {
            button.putClientProperty("FlatLaf.style", style.isEmpty() ? null : style);
        } catch (RuntimeException ex) {
            button.putClientProperty("FlatLaf.style", null);
        }
    }
}
