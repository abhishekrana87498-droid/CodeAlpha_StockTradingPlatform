package com.codealpha.stocktrading.view;

import com.codealpha.stocktrading.controller.TradingController;
import com.codealpha.stocktrading.model.TradeStats;
import com.codealpha.stocktrading.model.Transaction;
import com.codealpha.stocktrading.util.Money;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.FontMetrics;
import java.awt.GridLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.io.File;
import java.util.List;

/** The History page: statistics on top, every executed order (newest first) below. */
public class HistoryPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final int MAX_ENTRIES = 150;
    private final ScrollColumn timeline = new ScrollColumn(null) {
        private static final long serialVersionUID = 1L;

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getComponentCount() == 0) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2.setColor(Theme.textSecondary());
                    String msg = "No orders yet. Your buy and sell orders will appear here.";
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(msg, Math.max(12, (getWidth() - fm.stringWidth(msg)) / 2), 56);
                } finally {
                    g2.dispose();
                }
            }
        }
    };
    private transient List<Transaction> shown = List.of();
    private final SecondaryLabel footer = new SecondaryLabel(" ");
    private final StatCard ordersCard = new StatCard("ORDERS", Theme.INDIGO);
    private final StatCard winCard = new StatCard("WIN RATE", Theme.EMERALD);
    private final StatCard bestCard = new StatCard("BEST TRADE", Theme.AMBER);
    private final StatCard worstCard = new StatCard("WORST TRADE", Theme.RED);

    public HistoryPanel(TradingController controller) {
        super(new BorderLayout(0, 16));
        setOpaque(false);

        JPanel stats = new JPanel(new GridLayout(1, 4, 16, 0));
        stats.setOpaque(false);
        stats.add(ordersCard);
        stats.add(winCard);
        stats.add(bestCard);
        stats.add(worstCard);

        timeline.setLayout(new javax.swing.BoxLayout(timeline, javax.swing.BoxLayout.Y_AXIS));
        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(timeline, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(holder);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(28);

        JButton export = Buttons.secondary("Export CSV", e -> export(controller));
        JPanel south = new JPanel(new BorderLayout(12, 0));
        south.setOpaque(false);
        south.add(footer, BorderLayout.CENTER);
        south.add(export, BorderLayout.EAST);

        CardPanel tableCard = new CardPanel(new BorderLayout(0, 12));
        tableCard.add(scroll, BorderLayout.CENTER);
        tableCard.add(south, BorderLayout.SOUTH);

        add(new Reveal(stats), BorderLayout.NORTH);
        add(new Reveal(tableCard), BorderLayout.CENTER);
    }

    public void setRows(List<Transaction> rows) {
        if (!rows.equals(shown)) {
            shown = rows;
            timeline.removeAll();
            int count = Math.min(rows.size(), MAX_ENTRIES);
            for (int i = 0; i < count; i++) {
                timeline.add(new TimelineEntry(rows.get(i), i == 0, i == count - 1));
            }
            timeline.revalidate();
            timeline.repaint();
        }
        footer.setText(rows.size() + (rows.size() == 1 ? " order" : " orders")
                + " in total" + (rows.size() > MAX_ENTRIES ? " (latest " + MAX_ENTRIES + " shown)" : "") + ". Realized P/L is booked only when you sell.");

        TradeStats stats = TradeStats.of(rows);
        ordersCard.update(String.valueOf(stats.orders()), stats.buys() + " buys, " + stats.sells() + " sells");
        winCard.update(stats.sells() == 0 ? "-" : String.format(java.util.Locale.ROOT, "%.0f%%", stats.winRatePercent()),
                stats.winningSells() + " of " + stats.sells() + " sells in profit");
        bestCard.update(stats.bestTrade() == null ? "-" : Money.formatSigned(stats.bestTrade()),
                "Best realized sell", stats.bestTrade() == null ? null : Theme.pnlColor(stats.bestTrade().signum()));
        worstCard.update(stats.worstTrade() == null ? "-" : Money.formatSigned(stats.worstTrade()),
                "Worst realized sell", stats.worstTrade() == null ? null : Theme.pnlColor(stats.worstTrade().signum()));
    }

    private void export(TradingController controller) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export order history");
        chooser.setFileFilter(new FileNameExtensionFilter("CSV file (*.csv)", "csv"));
        chooser.setSelectedFile(new File("order-history.csv"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            if (!file.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".csv")) {
                file = new File(file.getParentFile(), file.getName() + ".csv");
            }
            controller.onExportHistory(file.toPath());
        }
    }
}
