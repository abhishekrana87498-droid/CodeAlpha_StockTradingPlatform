package com.codealpha.stocktrading.view;

import com.codealpha.stocktrading.model.HoldingView;
import com.codealpha.stocktrading.util.Money;

import javax.swing.JButton;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Consumer;

/** One owned stock as a wide card: value, profit/loss, share of the portfolio and Buy / Sell buttons. */
class HoldingCard extends JPanel {

    private static final long serialVersionUID = 1L;
    static final int HEIGHT = 112;

    private transient HoldingView holding;
    private double weight;          // share of the portfolio, 0..1
    private double shownWeight;     // animated
    private Color accent = DonutChart.colorFor(0);
    private boolean selected;
    private final JButton buy;
    private final JButton sell;
    private final transient Consumer<String> onSelect;

    HoldingCard(Consumer<String> onSelect, Consumer<String> onBuy, Consumer<String> onSell) {
        super(null);
        this.onSelect = onSelect;
        setOpaque(false);
        setPreferredSize(new Dimension(300, HEIGHT));
        setMinimumSize(new Dimension(100, HEIGHT));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, HEIGHT));
        buy = Buttons.buy("Buy", e -> onBuy.accept(holding.symbol()));
        sell = Buttons.sell("Sell", e -> onSell.accept(holding.symbol()));
        for (JButton b : new JButton[]{buy, sell}) {
            b.setMargin(new java.awt.Insets(2, 10, 2, 10));
            add(b);
        }
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (holding != null) {
                    onSelect.accept(holding.symbol());
                }
            }
        });
        setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
    }

    String symbol() {
        return holding == null ? "" : holding.symbol();
    }

    void setSelected(boolean value) {
        if (selected != value) {
            selected = value;
            repaint();
        }
    }

    void update(HoldingView view, double weightFraction, Color color) {
        boolean first = holding == null;
        this.holding = view;
        this.weight = weightFraction;
        this.accent = color;
        if (first || Animator.disabled()) {
            shownWeight = Animator.disabled() ? weightFraction : 0;
        }
        if (first && !Animator.disabled()) {
            Animator.run(800, t -> {
                shownWeight = weight * t;
                repaint();
            }, () -> {
                shownWeight = weight;
                repaint();
            });
        } else if (!first) {
            shownWeight = weight;
        }
        repaint();
    }

    @Override
    public void doLayout() {
        int bw = 62;
        int bh = 28;
        int y = getHeight() - bh - 12;
        sell.setBounds(getWidth() - 14 - bw, y, bw, bh);
        buy.setBounds(getWidth() - 14 - bw * 2 - 8, y, bw, bh);
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (holding == null) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth() - 1;
            int h = getHeight() - 1;
            RoundRectangle2D shape = new RoundRectangle2D.Double(0, 0, w, h, 18, 18);
            g2.setColor(Theme.surface());
            g2.fill(shape);
            g2.setColor(selected ? Theme.INDIGO : Theme.border());
            g2.setStroke(new java.awt.BasicStroke(selected ? 2f : 1f));
            g2.draw(selected ? new RoundRectangle2D.Double(1, 1, w - 2, h - 2, 18, 18) : shape);
            // coloured stripe that matches the donut slice
            g2.setColor(accent);
            g2.fillRoundRect(0, 14, 5, h - 28, 5, 5);

            Font base = getFont();
            int x = 20;
            g2.setFont(base.deriveFont(Font.BOLD, 16f));
            g2.setColor(Theme.textPrimary());
            g2.drawString(holding.symbol(), x, 28);
            FontMetrics fm = g2.getFontMetrics();
            int symbolW = fm.stringWidth(holding.symbol());
            g2.setFont(base.deriveFont(12f));
            g2.setColor(Theme.textSecondary());
            fm = g2.getFontMetrics();
            g2.drawString(StockCard.clip(holding.name(), fm, Math.max(40, w - 230 - symbolW)), x + symbolW + 10, 28);
            g2.drawString(holding.quantity() + (holding.quantity() == 1 ? " share" : " shares") + "  @  avg "
                    + Money.format(holding.averageCost()), x, 48);

            // right side: value and P/L
            Color pnl = Theme.pnlColor(holding.pnl().signum());
            String value = Money.format(holding.currentValue());
            g2.setFont(base.deriveFont(Font.BOLD, 16f));
            g2.setColor(Theme.textPrimary());
            fm = g2.getFontMetrics();
            g2.drawString(value, w - 16 - fm.stringWidth(value), 28);
            String pnlText = Money.formatSigned(holding.pnl()) + "  (" + Money.formatPercent(holding.pnlPercent()) + ")";
            g2.setFont(base.deriveFont(Font.BOLD, 12f));
            fm = g2.getFontMetrics();
            int pw = fm.stringWidth(pnlText) + 16;
            g2.setColor(new Color(pnl.getRed(), pnl.getGreen(), pnl.getBlue(), 38));
            g2.fillRoundRect(w - 16 - pw, 36, pw, 22, 22, 22);
            g2.setColor(pnl);
            g2.drawString(pnlText, w - 16 - pw + 8, 51);

            // weight bar
            int barY = h - 26;
            int barW = Math.max(60, w - 20 - 170 - 20);
            g2.setColor(Theme.track());
            g2.fillRoundRect(x, barY, barW, 8, 8, 8);
            g2.setColor(accent);
            g2.fillRoundRect(x, barY, (int) Math.max(8, barW * shownWeight), 8, 8, 8);
            g2.setFont(base.deriveFont(11f));
            g2.setColor(Theme.textSecondary());
            g2.drawString(String.format(java.util.Locale.ROOT, "%.1f%% of portfolio", weight * 100), x, barY - 6);
        } finally {
            g2.dispose();
        }
    }
}
