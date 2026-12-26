package com.codealpha.stocktrading.view;

import com.codealpha.stocktrading.model.Transaction;
import com.codealpha.stocktrading.model.TransactionType;
import com.codealpha.stocktrading.util.Money;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** One row of the History timeline: time, a coloured dot on a vertical line, and the order card. */
class TimelineEntry extends JComponent {

    private static final long serialVersionUID = 1L;
    private static final int HEIGHT = 74;
    private static final int LINE_X = 138;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.ENGLISH);

    private final transient Transaction tx;
    private final boolean first;
    private final boolean last;

    TimelineEntry(Transaction tx, boolean first, boolean last) {
        this.tx = tx;
        this.first = first;
        this.last = last;
        setOpaque(false);
        setPreferredSize(new Dimension(300, HEIGHT));
        setMinimumSize(new Dimension(100, HEIGHT));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, HEIGHT));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            boolean buy = tx.type() == TransactionType.BUY;
            Color color = buy ? Theme.gain() : Theme.loss();
            Font base = getFont();

            // time on the left
            g2.setFont(base.deriveFont(Font.BOLD, 13f));
            g2.setColor(Theme.textPrimary());
            FontMetrics fm = g2.getFontMetrics();
            String time = tx.time().format(TIME);
            g2.drawString(time, LINE_X - 22 - fm.stringWidth(time), h / 2 - 2);
            g2.setFont(base.deriveFont(11.5f));
            g2.setColor(Theme.textSecondary());
            fm = g2.getFontMetrics();
            String day = tx.time().format(DAY);
            g2.drawString(day, LINE_X - 22 - fm.stringWidth(day), h / 2 + 14);

            // line and dot
            g2.setColor(Theme.border());
            g2.setStroke(new java.awt.BasicStroke(2f));
            g2.drawLine(LINE_X, first ? h / 2 : 0, LINE_X, last ? h / 2 : h);
            g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 60));
            g2.fillOval(LINE_X - 11, h / 2 - 11, 22, 22);
            g2.setColor(color);
            g2.fillOval(LINE_X - 6, h / 2 - 6, 12, 12);

            // card
            int cx = LINE_X + 26;
            int cw = w - cx - 4;
            int ch = h - 12;
            g2.setColor(Theme.surface());
            g2.fillRoundRect(cx, 6, cw, ch, 16, 16);
            g2.setColor(Theme.border());
            g2.setStroke(new java.awt.BasicStroke(1f));
            g2.drawRoundRect(cx, 6, cw - 1, ch - 1, 16, 16);

            g2.setFont(base.deriveFont(Font.BOLD, 13f));
            g2.setColor(color);
            String title = (buy ? "BOUGHT " : "SOLD ") + tx.quantity() + " " + tx.symbol();
            g2.drawString(title, cx + 16, 6 + ch / 2 - 3);
            g2.setFont(base.deriveFont(12f));
            g2.setColor(Theme.textSecondary());
            g2.drawString("at " + Money.format(tx.price()) + " per share", cx + 16, 6 + ch / 2 + 15);

            g2.setFont(base.deriveFont(Font.BOLD, 15f));
            g2.setColor(Theme.textPrimary());
            fm = g2.getFontMetrics();
            String total = Money.format(tx.total());
            g2.drawString(total, cx + cw - 16 - fm.stringWidth(total), 6 + ch / 2 - 3);
            if (!buy) {
                Color pnl = Theme.pnlColor(tx.realizedPnl().signum());
                String text = "P/L " + Money.formatSigned(tx.realizedPnl());
                g2.setFont(base.deriveFont(Font.BOLD, 11.5f));
                fm = g2.getFontMetrics();
                int pw = fm.stringWidth(text) + 14;
                g2.setColor(new Color(pnl.getRed(), pnl.getGreen(), pnl.getBlue(), 38));
                g2.fillRoundRect(cx + cw - 16 - pw, 6 + ch / 2 + 3, pw, 20, 20, 20);
                g2.setColor(pnl);
                g2.drawString(text, cx + cw - 16 - pw + 7, 6 + ch / 2 + 17);
            }
        } finally {
            g2.dispose();
        }
    }
}
