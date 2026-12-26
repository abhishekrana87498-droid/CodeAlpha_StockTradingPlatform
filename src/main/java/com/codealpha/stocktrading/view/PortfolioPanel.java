package com.codealpha.stocktrading.view;

import com.codealpha.stocktrading.controller.TradingController;
import com.codealpha.stocktrading.model.HoldingView;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Portfolio page: an animated donut chart on the left and one card per owned stock on the
 * right, each with its profit/loss, its share of the portfolio and Buy / Sell buttons.
 */
public class PortfolioPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient TradingController controller;
    private final DonutChart donut = new DonutChart();
    private final JPanel list = new ScrollColumn(null) {
        private static final long serialVersionUID = 1L;

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getComponentCount() == 0) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2.setColor(Theme.textSecondary());
                    String msg = "You do not own any shares yet. Open the Market page and buy your first stock.";
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(msg, Math.max(12, (getWidth() - fm.stringWidth(msg)) / 2), 60);
                } finally {
                    g2.dispose();
                }
            }
        }
    };
    private final transient Map<String, HoldingCard> cards = new HashMap<>();
    private transient List<String> shownSymbols = List.of();
    private String selected;

    public PortfolioPanel(TradingController controller) {
        super(new BorderLayout(16, 0));
        this.controller = controller;
        setOpaque(false);

        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        JPanel listHolder = new JPanel(new BorderLayout());
        listHolder.setOpaque(false);
        listHolder.add(list, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(listHolder);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(28);

        donut.setPreferredSize(new Dimension(310, 100));
        add(new Reveal(donut), BorderLayout.WEST);
        add(new Reveal(scroll), BorderLayout.CENTER);
    }

    /** Replaces the data; cards are updated in place so the animations are not restarted every tick. */
    public void setRows(List<HoldingView> rows) {
        donut.setHoldings(rows);
        List<HoldingView> sorted = new ArrayList<>(rows);
        sorted.sort(Comparator.comparing(HoldingView::currentValue).reversed());
        BigDecimal total = BigDecimal.ZERO;
        for (HoldingView h : sorted) {
            total = total.add(h.currentValue());
        }
        List<String> symbols = new ArrayList<>();
        for (int i = 0; i < sorted.size(); i++) {
            HoldingView h = sorted.get(i);
            symbols.add(h.symbol());
            HoldingCard card = cards.computeIfAbsent(h.symbol(), s -> {
                HoldingCard c = new HoldingCard(controller::onStockSelected, controller::onBuy, controller::onSell);
                c.setSelected(s.equals(selected));
                return c;
            });
            double weight = total.signum() == 0 ? 0 : h.currentValue().doubleValue() / total.doubleValue();
            card.update(h, weight, DonutChart.colorFor(i));
        }
        cards.keySet().removeIf(s -> !symbols.contains(s));
        if (!symbols.equals(shownSymbols)) {
            shownSymbols = symbols;
            list.removeAll();
            for (String symbol : symbols) {
                list.add(cards.get(symbol));
                list.add(Box.createVerticalStrut(10));
            }
            list.revalidate();
            list.repaint();
        }
    }

    /** Highlights the card of the stock that is charted. */
    public void selectSymbol(String symbol) {
        selected = symbol;
        for (HoldingCard card : cards.values()) {
            card.setSelected(card.symbol().equals(symbol));
        }
    }
}
