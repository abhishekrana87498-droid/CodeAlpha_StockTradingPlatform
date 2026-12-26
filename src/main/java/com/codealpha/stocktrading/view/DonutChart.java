package com.codealpha.stocktrading.view;

import com.codealpha.stocktrading.model.HoldingView;
import com.codealpha.stocktrading.util.Money;

import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Arc2D;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Ring chart of the portfolio split. The ring sweeps in when the data arrives; hover shows a slice. */
public class DonutChart extends CardPanel {

    private static final long serialVersionUID = 1L;
    static final Color[] PALETTE = {
            new Color(0x7C8CFF), new Color(0x38BDF8), new Color(0xFBBF24),
            new Color(0x34D399), new Color(0xA78BFA), new Color(0xFB7185),
            new Color(0xF472B6), new Color(0x2DD4BF), new Color(0xFB923C)};

    private transient List<HoldingView> holdings = List.of();
    private BigDecimal total = BigDecimal.ZERO;
    private double sweep = 1.0;
    private int hovered = -1;
    private transient Timer sweepTimer;
    private transient String signature = "";

    public DonutChart() {
        super(new java.awt.BorderLayout());
        setPreferredSize(new Dimension(300, 300));
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int now = sliceAt(e.getX(), e.getY());
                if (now != hovered) {
                    hovered = now;
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = -1;
                repaint();
            }
        };
        addMouseMotionListener(mouse);
        addMouseListener(mouse);
    }

    static Color colorFor(int index) {
        return PALETTE[index % PALETTE.length];
    }

    /** Index of a stock in the colour order (largest holding first) so cards can use matching colours. */
    int indexOf(String symbol) {
        for (int i = 0; i < holdings.size(); i++) {
            if (holdings.get(i).symbol().equals(symbol)) {
                return i;
            }
        }
        return 0;
    }

    public void setHoldings(List<HoldingView> rows) {
        List<HoldingView> sorted = new ArrayList<>(rows);
        sorted.sort(Comparator.comparing(HoldingView::currentValue).reversed());
        BigDecimal sum = BigDecimal.ZERO;
        StringBuilder sig = new StringBuilder();
        for (HoldingView h : sorted) {
            sum = sum.add(h.currentValue());
            sig.append(h.symbol()).append(',');
        }
        boolean changed = !sig.toString().equals(signature);
        signature = sig.toString();
        holdings = sorted;
        total = sum;
        if (changed && !sorted.isEmpty() && !Animator.disabled()) {
            if (sweepTimer != null) {
                sweepTimer.stop();
            }
            sweep = 0;
            sweepTimer = Animator.run(900, t -> {
                sweep = t;
                repaint();
            }, null);
        } else if (sorted.isEmpty()) {
            sweep = 1;
        }
        repaint();
    }

    private int[] geometry() {
        int size = Math.min(getWidth() - 40, getHeight() - 120);
        size = Math.max(size, 80);
        return new int[]{(getWidth() - size) / 2, 26, size};
    }

    private int sliceAt(int mx, int my) {
        if (holdings.isEmpty() || total.signum() == 0) {
            return -1;
        }
        int[] geo = geometry();
        double cx = geo[0] + geo[2] / 2.0;
        double cy = geo[1] + geo[2] / 2.0;
        double dx = mx - cx;
        double dy = my - cy;
        double dist = Math.hypot(dx, dy);
        double outer = geo[2] / 2.0 + 6;
        double inner = outer - 38;
        if (dist < inner || dist > outer) {
            return -1;
        }
        double angle = Math.toDegrees(Math.atan2(-dy, dx));          // 0 = east, counter-clockwise
        double fromTop = ((90 - angle) % 360 + 360) % 360;            // clockwise from 12 o'clock
        double acc = 0;
        for (int i = 0; i < holdings.size(); i++) {
            acc += holdings.get(i).currentValue().doubleValue() / total.doubleValue() * 360;
            if (fromTop <= acc) {
                return i;
            }
        }
        return -1;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int[] geo = geometry();
            int size = geo[2];
            Font base = getFont();

            g2.setFont(base.deriveFont(Font.BOLD, base.getSize2D() + 1f));
            g2.setColor(Theme.textPrimary());
            g2.drawString("Allocation", 18, 24);

            int ringX = geo[0];
            int ringY = geo[1] + 10;
            // background ring
            g2.setStroke(new BasicStroke(30f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
            g2.setColor(Theme.track());
            g2.draw(new Arc2D.Double(ringX, ringY, size, size, 0, 360, Arc2D.OPEN));

            boolean any = !holdings.isEmpty() && total.signum() > 0;
            if (any) {
                double start = 90;
                double drawn = 360 * sweep;
                double used = 0;
                for (int i = 0; i < holdings.size(); i++) {
                    double part = holdings.get(i).currentValue().doubleValue() / total.doubleValue() * 360;
                    double visible = Math.max(0, Math.min(part, drawn - used));
                    used += part;
                    if (visible <= 0) {
                        break;
                    }
                    double gapDeg = holdings.size() > 1 ? Math.min(2.0, visible / 2) : 0;
                    float width = i == hovered ? 38f : 30f;
                    g2.setStroke(new BasicStroke(width, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
                    g2.setColor(colorFor(i));
                    g2.draw(new Arc2D.Double(ringX, ringY, size, size, start - gapDeg / 2 * 0, -(visible - gapDeg),
                            Arc2D.OPEN));
                    start -= part;
                }
            }

            // centre text
            String top;
            String mid;
            String low;
            Color midColor = Theme.textPrimary();
            if (any && hovered >= 0) {
                HoldingView h = holdings.get(hovered);
                top = h.symbol();
                mid = String.format(java.util.Locale.ROOT, "%.1f%%",
                        h.currentValue().doubleValue() / total.doubleValue() * 100);
                low = Money.format(h.currentValue());
                midColor = colorFor(hovered);
            } else {
                top = "TOTAL VALUE";
                mid = Money.format(total);
                low = holdings.size() + (holdings.size() == 1 ? " stock" : " stocks");
            }
            int cx = ringX + size / 2;
            int cy = ringY + size / 2;
            g2.setFont(base.deriveFont(Font.BOLD, 11f));
            g2.setColor(Theme.textSecondary());
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(top, cx - fm.stringWidth(top) / 2, cy - 14);
            g2.setFont(base.deriveFont(Font.BOLD, mid.length() > 10 ? 17f : 22f));
            g2.setColor(midColor);
            fm = g2.getFontMetrics();
            g2.drawString(mid, cx - fm.stringWidth(mid) / 2, cy + 10);
            g2.setFont(base.deriveFont(11.5f));
            g2.setColor(Theme.textSecondary());
            fm = g2.getFontMetrics();
            g2.drawString(low, cx - fm.stringWidth(low) / 2, cy + 30);

            // legend
            int ly = ringY + size + 34;
            g2.setFont(base.deriveFont(12f));
            fm = g2.getFontMetrics();
            int x = 18;
            for (int i = 0; i < holdings.size(); i++) {
                String label = holdings.get(i).symbol() + " "
                        + String.format(java.util.Locale.ROOT, "%.0f%%",
                        total.signum() == 0 ? 0 : holdings.get(i).currentValue().doubleValue()
                                / total.doubleValue() * 100);
                int itemW = fm.stringWidth(label) + 24;
                if (x + itemW > getWidth() - 12) {
                    x = 18;
                    ly += 20;
                }
                if (ly > getHeight() - 8) {
                    break;
                }
                g2.setColor(colorFor(i));
                g2.fillRoundRect(x, ly - 9, 10, 10, 4, 4);
                g2.setColor(Theme.textSecondary());
                g2.drawString(label, x + 16, ly);
                x += itemW;
            }
            if (holdings.isEmpty()) {
                g2.setColor(Theme.textSecondary());
                g2.setFont(base.deriveFont(12f));
                String msg = "Buy a stock to fill the ring";
                fm = g2.getFontMetrics();
                g2.drawString(msg, (getWidth() - fm.stringWidth(msg)) / 2, ly);
            }
        } finally {
            g2.dispose();
        }
    }
}
