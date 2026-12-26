package com.codealpha.stocktrading.view;

import com.codealpha.stocktrading.model.HoldingView;
import com.codealpha.stocktrading.util.Money;

import javax.swing.Timer;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** One coloured bar that shows how the portfolio value is split between the stocks, plus a legend. */
public class AllocationBar extends CardPanel {

    private static final long serialVersionUID = 1L;
    private static final Color[] PALETTE = {
            new Color(0x7C8CFF), new Color(0x38BDF8), new Color(0xFBBF24),
            new Color(0x34D399), new Color(0xA78BFA), new Color(0xFB7185)};

    private transient List<HoldingView> holdings = List.of();
    private double grow = 1.0;
    private transient Timer growTimer;

    public AllocationBar() {
        super(new java.awt.BorderLayout());
        setPreferredSize(new Dimension(300, 118));
    }

    public void setHoldings(List<HoldingView> rows) {
        boolean first = holdings.isEmpty() && !rows.isEmpty();
        List<HoldingView> sorted = new ArrayList<>(rows);
        sorted.sort(Comparator.comparing(HoldingView::currentValue).reversed());
        this.holdings = sorted;
        if (first && !Animator.disabled()) {
            if (growTimer != null) {
                growTimer.stop();
            }
            grow = 0;
            growTimer = Animator.run(600, t -> {
                grow = t;
                repaint();
            }, null);
        }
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
            int top = getInsets().top;
            int width = getWidth() - getInsets().left - getInsets().right;

            Font base = getFont();
            g2.setFont(base.deriveFont(Font.BOLD, base.getSize2D() + 1f));
            g2.setColor(Theme.textPrimary());
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString("Allocation by value", left, top + fm.getAscent());

            int barY = top + fm.getHeight() + 8;
            g2.setColor(Theme.track());
            g2.fill(new RoundRectangle2D.Double(left, barY, width, 14, 14, 14));

            BigDecimal total = BigDecimal.ZERO;
            for (HoldingView h : holdings) {
                total = total.add(h.currentValue());
            }
            if (holdings.isEmpty() || total.signum() == 0) {
                g2.setFont(base);
                g2.setColor(Theme.textSecondary());
                g2.drawString("Nothing to show yet. Buy a stock to see your allocation.", left, barY + 44);
                return;
            }

            java.awt.Shape oldClip = g2.getClip();
            g2.clip(new RoundRectangle2D.Double(left, barY, width * grow, 14, 14, 14));
            double x = left;
            int index = 0;
            for (HoldingView h : holdings) {
                double w = width * h.currentValue().doubleValue() / total.doubleValue();
                g2.setColor(PALETTE[index % PALETTE.length]);
                g2.fill(new java.awt.geom.Rectangle2D.Double(x, barY, Math.max(0, w - 2), 14));
                x += w;
                index++;
            }
            g2.setClip(oldClip);

            // legend
            g2.setFont(base);
            fm = g2.getFontMetrics();
            int lx = left;
            int ly = barY + 14 + 22;
            index = 0;
            for (HoldingView h : holdings) {
                double pct = h.currentValue().doubleValue() * 100.0 / total.doubleValue();
                String label = h.symbol() + "  " + String.format(java.util.Locale.ROOT, "%.1f%%", pct);
                int itemWidth = fm.stringWidth(label) + 28;
                if (lx + itemWidth > left + width) {
                    lx = left;
                    ly += fm.getHeight() + 4;
                }
                g2.setColor(PALETTE[index % PALETTE.length]);
                g2.fillRoundRect(lx, ly - 9, 10, 10, 3, 3);
                g2.setColor(Theme.textSecondary());
                g2.drawString(label, lx + 16, ly);
                lx += itemWidth + 6;
                index++;
            }
            setToolTipText("Total invested value: " + Money.format(total));
        } finally {
            g2.dispose();
        }
    }
}
