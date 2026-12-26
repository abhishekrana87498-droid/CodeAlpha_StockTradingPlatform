package com.codealpha.stocktrading.view;

import com.codealpha.stocktrading.model.Stock;
import com.codealpha.stocktrading.util.Money;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.math.BigDecimal;
import java.util.List;
import java.util.function.Consumer;

/**
 * One stock drawn as a rounded tile: symbol, company, live price, change pill, sparkline and a
 * star. It lifts and glows when the mouse is over it and flashes when the price changes.
 */
class StockCard extends JComponent {

    private static final long serialVersionUID = 1L;
    private static final int POINTS = 40;
    private static final long FLASH_NANOS = 900_000_000L;

    private final boolean big;
    private transient Stock stock;
    private int held;
    private boolean watched;
    private boolean selected;
    private double hover;          // 0..1, animated
    private boolean hovering;
    private transient BigDecimal lastPrice;
    private long flashStart;
    private int flashSign;
    private final transient Timer hoverTimer;
    private final Rectangle starBounds = new Rectangle();

    StockCard(boolean big, Consumer<String> onSelect, Consumer<String> onStar, Consumer<String> onTrade) {
        this.big = big;
        setOpaque(false);
        setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        hoverTimer = new Timer(16, e -> {
            hover += hovering ? 0.16 : -0.16;
            if (hover >= 1 || hover <= 0) {
                hover = Math.max(0, Math.min(1, hover));
                ((Timer) e.getSource()).stop();
            }
            repaint();
        });
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovering = true;
                if (Animator.disabled()) {
                    hover = 1;
                    repaint();
                } else {
                    hoverTimer.start();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovering = false;
                if (Animator.disabled()) {
                    hover = 0;
                    repaint();
                } else {
                    hoverTimer.start();
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (stock == null) {
                    return;
                }
                if (starBounds.contains(e.getPoint())) {
                    onStar.accept(stock.getSymbol());
                } else if (e.getClickCount() == 2) {
                    onTrade.accept(stock.getSymbol());
                } else {
                    onSelect.accept(stock.getSymbol());
                }
            }
        });
    }

    String symbol() {
        return stock == null ? "" : stock.getSymbol();
    }

    Stock stock() {
        return stock;
    }

    void setSelected(boolean value) {
        if (selected != value) {
            selected = value;
            repaint();
        }
    }

    boolean isFlashing() {
        return flashStart != 0 && System.nanoTime() - flashStart < FLASH_NANOS;
    }

    void update(Stock newStock, int heldShares, boolean isWatched) {
        BigDecimal price = newStock.getPrice();
        if (lastPrice != null && price.compareTo(lastPrice) != 0) {
            flashStart = System.nanoTime();
            flashSign = price.compareTo(lastPrice) > 0 ? 1 : -1;
        }
        lastPrice = price;
        this.stock = newStock;
        this.held = heldShares;
        this.watched = isWatched;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (stock == null) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int lift = (int) Math.round(hover * 3);
            int w = getWidth() - 1;
            int h = getHeight() - 1 - 3;
            g2.translate(0, 3 - lift);
            RoundRectangle2D shape = new RoundRectangle2D.Double(0, 0, w, h, 18, 18);

            g2.setColor(blend(Theme.surface(), Theme.border(), 0.45 * hover));
            g2.fill(shape);
            if (isFlashing()) {
                double t = (System.nanoTime() - flashStart) / (double) FLASH_NANOS;
                Color base = flashSign > 0 ? Theme.gain() : Theme.loss();
                g2.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), (int) (46 * (1 - t))));
                g2.fill(shape);
            }
            if (selected) {
                g2.setColor(Theme.INDIGO);
                g2.setStroke(new BasicStroke(2f));
                g2.draw(new RoundRectangle2D.Double(1, 1, w - 2, h - 2, 18, 18));
            } else {
                g2.setColor(blend(Theme.border(), Theme.INDIGO, 0.6 * hover));
                g2.setStroke(new BasicStroke(1f));
                g2.draw(shape);
            }

            double percent = stock.getChangePercent();
            Color trend = Theme.pnlColor(Math.abs(percent) < 0.004 ? 0 : (percent > 0 ? 1 : -1));
            int pad = 14;
            Font base = getFont();

            // symbol and company
            g2.setFont(base.deriveFont(Font.BOLD, big ? 17f : 15f));
            g2.setColor(Theme.textPrimary());
            g2.drawString(stock.getSymbol(), pad, pad + (big ? 17 : 14));
            g2.setFont(base.deriveFont(big ? 12.5f : 11.5f));
            g2.setColor(Theme.textSecondary());
            FontMetrics fm = g2.getFontMetrics();
            int textTop = pad + (big ? 36 : 32);
            g2.drawString(clip(stock.getName(), fm, w - pad * 2 - 34), pad, textTop);

            // star
            starBounds.setBounds(w - 34, 6, 28, 28);
            Path2D star = Sidebar.star(w - 20, 20, 8.5, 3.8);
            if (watched) {
                g2.setColor(Theme.AMBER);
                g2.fill(star);
            } else {
                g2.setColor(blend(Theme.textSecondary(), Theme.AMBER, 0.5 * hover));
                g2.setStroke(new BasicStroke(1.4f));
                g2.draw(star);
            }

            // price
            g2.setFont(base.deriveFont(Font.BOLD, big ? 23f : 19f));
            g2.setColor(Theme.textPrimary());
            int priceY = textTop + (big ? 34 : 28);
            String price = Money.format(stock.getPrice());
            g2.drawString(price, pad, priceY);

            // change pill
            g2.setFont(base.deriveFont(Font.BOLD, 11.5f));
            fm = g2.getFontMetrics();
            String change = Money.formatPercent(percent);
            int pillW = fm.stringWidth(change) + 16;
            int pillY = priceY + 10;
            g2.setColor(new Color(trend.getRed(), trend.getGreen(), trend.getBlue(), 38));
            g2.fillRoundRect(pad, pillY, pillW, 22, 22, 22);
            g2.setColor(trend);
            g2.drawString(change, pad + 8, pillY + 15);

            // sparkline in the free area at the right / bottom
            int sparkX = pad + Math.max(pillW + 12, (int) (w * 0.42));
            int sparkW = w - pad - sparkX;
            Rectangle spark = new Rectangle(sparkX, priceY - (big ? 36 : 28), sparkW, big ? 66 : 50);
            drawSparkline(g2, spark, trend);

            // footer: sector and shares held
            g2.setFont(base.deriveFont(11f));
            g2.setColor(Theme.textSecondary());
            fm = g2.getFontMetrics();
            int footY = h - 12;
            g2.drawString(clip(stock.getSector(), fm, (int) (w * 0.5)), pad, footY);
            if (held > 0) {
                String badge = "Held " + held;
                g2.setFont(base.deriveFont(Font.BOLD, 11f));
                fm = g2.getFontMetrics();
                int bw = fm.stringWidth(badge) + 14;
                g2.setColor(new Color(0x7C, 0x8C, 0xFF, 48));
                g2.fillRoundRect(w - pad - bw, footY - 13, bw, 19, 19, 19);
                g2.setColor(Theme.INDIGO);
                g2.drawString(badge, w - pad - bw + 7, footY);
            }
        } finally {
            g2.dispose();
        }
    }

    private void drawSparkline(Graphics2D g2, Rectangle area, Color color) {
        List<BigDecimal> all = stock.getHistory();
        List<BigDecimal> data = all.subList(Math.max(0, all.size() - POINTS), all.size());
        if (data.size() < 2 || area.width < 20) {
            return;
        }
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        for (BigDecimal v : data) {
            min = Math.min(min, v.doubleValue());
            max = Math.max(max, v.doubleValue());
        }
        double span = Math.max(max - min, 1e-9);
        Path2D line = new Path2D.Double();
        for (int i = 0; i < data.size(); i++) {
            double x = area.x + area.width * i / (double) (data.size() - 1);
            double y = area.y + area.height - (data.get(i).doubleValue() - min) / span * area.height;
            if (i == 0) {
                line.moveTo(x, y);
            } else {
                line.lineTo(x, y);
            }
        }
        Path2D fill = new Path2D.Double(line);
        fill.lineTo(area.x + area.width, area.y + area.height + 6);
        fill.lineTo(area.x, area.y + area.height + 6);
        fill.closePath();
        g2.setPaint(new GradientPaint(0, area.y, new Color(color.getRed(), color.getGreen(), color.getBlue(), 70),
                0, area.y + area.height + 6, new Color(color.getRed(), color.getGreen(), color.getBlue(), 0)));
        g2.fill(fill);
        g2.setColor(color);
        g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(line);
    }

    static String clip(String text, FontMetrics fm, int maxWidth) {
        if (fm.stringWidth(text) <= maxWidth) {
            return text;
        }
        String cut = text;
        while (cut.length() > 1 && fm.stringWidth(cut + "...") > maxWidth) {
            cut = cut.substring(0, cut.length() - 1);
        }
        return cut + "...";
    }

    static Color blend(Color a, Color b, double t) {
        t = Math.max(0, Math.min(1, t));
        return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }
}
