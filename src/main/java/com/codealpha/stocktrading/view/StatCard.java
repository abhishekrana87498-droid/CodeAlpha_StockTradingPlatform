package com.codealpha.stocktrading.view;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.math.BigDecimal;
import java.util.function.Function;

/**
 * Small KPI card: coloured accent, caption, big value and a hint line.
 * Everything is painted manually so the card looks identical on every platform.
 */
public class StatCard extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int PADDING = 16;

    private final String title;
    private final Color accent;
    private String value = "--";
    private String hint = " ";
    private Color valueColor;
    private transient BigDecimal shown;
    private transient Timer countTimer;

    public StatCard(String title, Color accent) {
        this.title = title;
        this.accent = accent;
        setOpaque(false);
        setPreferredSize(new Dimension(190, 104));
    }

    /** @param color colour of the big value, or {@code null} for the normal text colour */
    public void update(String newValue, String newHint, Color color) {
        this.value = newValue;
        this.hint = newHint;
        this.valueColor = color;
        repaint();
    }

    /**
     * Shows a money value that counts smoothly from the old number to the new one.
     *
     * @param format turns the (animated) number into the text that is drawn
     */
    public void update(BigDecimal target, Function<BigDecimal, String> format, String newHint, Color color) {
        this.hint = newHint;
        this.valueColor = color;
        if (countTimer != null) {
            countTimer.stop();
        }
        if (shown == null || Animator.disabled() || shown.compareTo(target) == 0) {
            shown = target;
            this.value = format.apply(target);
            repaint();
            return;
        }
        BigDecimal from = shown;
        BigDecimal delta = target.subtract(from);
        countTimer = Animator.run(450, t -> {
            shown = from.add(delta.multiply(BigDecimal.valueOf(t))).setScale(2, java.math.RoundingMode.HALF_UP);
            this.value = format.apply(shown);
            repaint();
        }, () -> {
            shown = target;
            this.value = format.apply(target);
            repaint();
        });
    }

    public void update(String newValue, String newHint) {
        update(newValue, newHint, null);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            g2.setColor(Theme.surface());
            g2.fillRoundRect(0, 0, w - 1, h - 1, 16, 16);
            g2.setColor(Theme.border());
            g2.drawRoundRect(0, 0, w - 1, h - 1, 16, 16);

            // accent pill
            g2.setColor(accent);
            g2.fillRoundRect(PADDING, PADDING, 26, 4, 4, 4);

            int textWidth = w - 2 * PADDING;
            Font base = getFont();

            // caption
            Font captionFont = base.deriveFont(Font.BOLD, base.getSize2D() - 1f);
            g2.setFont(captionFont);
            FontMetrics fm = g2.getFontMetrics();
            int y = PADDING + 4 + 8 + fm.getAscent();
            g2.setColor(Theme.textSecondary());
            g2.drawString(ellipsize(title, fm, textWidth), PADDING, y);

            // value
            Font valueFont = base.deriveFont(Font.BOLD, base.getSize2D() + 9f);
            g2.setFont(valueFont);
            fm = g2.getFontMetrics();
            y += 6 + fm.getAscent();
            g2.setColor(valueColor != null ? valueColor : Theme.textPrimary());
            g2.drawString(ellipsize(value, fm, textWidth), PADDING, y);

            // hint
            Font hintFont = base.deriveFont(Font.PLAIN, base.getSize2D() - 1f);
            g2.setFont(hintFont);
            fm = g2.getFontMetrics();
            y += 6 + fm.getAscent();
            g2.setColor(Theme.textSecondary());
            g2.drawString(ellipsize(hint, fm, textWidth), PADDING, y);
        } finally {
            g2.dispose();
        }
    }

    static String ellipsize(String text, FontMetrics fm, int maxWidth) {
        if (fm.stringWidth(text) <= maxWidth) {
            return text;
        }
        String dots = "...";
        int end = text.length();
        while (end > 0 && fm.stringWidth(text.substring(0, end) + dots) > maxWidth) {
            end--;
        }
        return text.substring(0, end) + dots;
    }
}
