package com.codealpha.stocktrading.view;

import com.codealpha.stocktrading.model.Stock;
import com.codealpha.stocktrading.util.Money;

import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** "Top movers": the three biggest gainers and the three biggest losers right now. */
public class MoversPanel extends CardPanel {

    private static final long serialVersionUID = 1L;
    private static final int ROW = 38;

    private transient List<Stock> gainers = List.of();
    private transient List<Stock> losers = List.of();

    public MoversPanel() {
        super(new java.awt.BorderLayout());
        setPreferredSize(new Dimension(300, 196));
    }

    public void update(List<Stock> stocks) {
        List<Stock> sorted = new ArrayList<>(stocks);
        sorted.sort(Comparator.comparingDouble(Stock::getChangePercent).reversed());
        int n = Math.min(3, sorted.size());
        gainers = new ArrayList<>(sorted.subList(0, n));
        List<Stock> tail = new ArrayList<>(sorted.subList(Math.max(n, sorted.size() - 3), sorted.size()));
        java.util.Collections.reverse(tail);
        losers = tail;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int left = getInsets().left;
            int right = getWidth() - getInsets().right;
            int y = getInsets().top;

            Font base = getFont();
            g2.setFont(base.deriveFont(Font.BOLD, base.getSize2D() + 1f));
            g2.setColor(Theme.textPrimary());
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString("Top movers", left, y + fm.getAscent());
            y += fm.getHeight() + 12;

            int gap = 24;
            int half = (right - left - gap) / 2;
            paintGroup(g2, "GAINERS", gainers, left, left + half, y);
            paintGroup(g2, "LOSERS", losers, left + half + gap, right, y);
        } finally {
            g2.dispose();
        }
    }

    private void paintGroup(Graphics2D g2, String caption, List<Stock> rows, int left, int right, int y) {
        Font base = getFont();
        g2.setFont(base.deriveFont(Font.BOLD, base.getSize2D() - 2f));
        g2.setColor(Theme.textSecondary());
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(caption, left, y + fm.getAscent());
        y += fm.getHeight() + 6;

        for (Stock s : rows) {
            double pct = s.getChangePercent();
            int signum = Math.abs(pct) < 0.004 ? 0 : (pct > 0 ? 1 : -1);

            g2.setFont(base.deriveFont(Font.BOLD));
            fm = g2.getFontMetrics();
            g2.setColor(Theme.textPrimary());
            g2.drawString(StatCard.ellipsize(s.getSymbol(), fm, (right - left) * 6 / 10), left, y + 14);
            g2.setFont(base.deriveFont(base.getSize2D() - 1.5f));
            g2.setColor(Theme.textSecondary());
            g2.drawString(StatCard.ellipsize(s.getName(), g2.getFontMetrics(), (right - left) * 6 / 10), left, y + 29);

            g2.setFont(base.deriveFont(Font.BOLD));
            fm = g2.getFontMetrics();
            String change = Money.formatPercent(pct);
            g2.setColor(Theme.pnlColor(signum));
            g2.drawString(change, right - fm.stringWidth(change), y + 14);
            g2.setFont(base.deriveFont(base.getSize2D() - 1.5f));
            fm = g2.getFontMetrics();
            String price = Money.format(s.getPrice());
            g2.setColor(Theme.textSecondary());
            g2.drawString(price, right - fm.stringWidth(price), y + 29);
            y += ROW;
        }
    }
}
