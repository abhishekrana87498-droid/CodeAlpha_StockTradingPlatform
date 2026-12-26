package com.codealpha.stocktrading.view;

import com.codealpha.stocktrading.model.Stock;
import com.codealpha.stocktrading.model.TransactionType;
import com.codealpha.stocktrading.util.Money;

import javax.swing.BorderFactory;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import javax.swing.JPanel;
import javax.swing.table.TableCellRenderer;
import java.util.List;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Table cell renderers shared by the market, portfolio and history tables. */
final class Renderers {

    private static final Border PADDING = BorderFactory.createEmptyBorder(0, 8, 0, 12);

    private Renderers() {
    }

    /**
     * Base class of all renderers. Swing reuses one renderer object for every cell, and
     * {@link DefaultTableCellRenderer} remembers the last colour set with setForeground. So the
     * colour is reset before every cell, otherwise an empty cell would keep the green/red of the
     * cell painted before it.
     */
    private abstract static class BaseCell extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            setForeground(null);
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            setBorder(PADDING);
            if (!selected) {
                colorize(value);
            }
            return this;
        }

        /** Hook for subclasses that colour the text; only called for non-selected rows. */
        protected void colorize(Object value) {
            // no colour by default
        }
    }

    /** Plain left aligned text with the same padding as the other cells (symbols, company names). */
    static class TextCell extends BaseCell {
        private static final long serialVersionUID = 1L;
    }

    /** Right aligned money value, for example ₹2,850.10. */
    static class MoneyCell extends BaseCell {
        private static final long serialVersionUID = 1L;

        MoneyCell() {
            setHorizontalAlignment(SwingConstants.RIGHT);
        }

        @Override
        protected void setValue(Object value) {
            setText(value instanceof BigDecimal b ? Money.format(b) : "-");
        }
    }

    /** Money with a sign and gain/loss colour, for example +₹1,250.00 in green. */
    static class SignedMoneyCell extends MoneyCell {
        private static final long serialVersionUID = 1L;

        @Override
        protected void setValue(Object value) {
            setText(value instanceof BigDecimal b ? Money.formatSigned(b) : "-");
        }

        @Override
        protected void colorize(Object value) {
            if (value instanceof BigDecimal b) {
                setForeground(Theme.pnlColor(b.signum()));
            }
        }
    }

    /** Percentage with sign and gain/loss colour, for example +1.25%. */
    static class PercentCell extends BaseCell {
        private static final long serialVersionUID = 1L;

        PercentCell() {
            setHorizontalAlignment(SwingConstants.RIGHT);
        }

        @Override
        protected void setValue(Object value) {
            setText(value instanceof Double d ? Money.formatPercent(d) : "-");
        }

        @Override
        protected void colorize(Object value) {
            if (value instanceof Double d) {
                setForeground(Theme.pnlColor(Math.abs(d) < 0.004 ? 0 : (d > 0 ? 1 : -1)));
            }
        }
    }

    /** Centered cell (used for quantities); zero is shown as a dash. */
    static class CenterCell extends BaseCell {
        private static final long serialVersionUID = 1L;

        CenterCell() {
            setHorizontalAlignment(SwingConstants.CENTER);
        }

        @Override
        protected void setValue(Object value) {
            setText(value instanceof Integer i && i == 0 ? "-" : String.valueOf(value));
        }
    }

    /** Bold, coloured BUY / SELL label. */
    static class TypeCell extends BaseCell {
        private static final long serialVersionUID = 1L;

        TypeCell() {
            setHorizontalAlignment(SwingConstants.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            setFont(getFont().deriveFont(Font.BOLD));
            return this;
        }

        @Override
        protected void setValue(Object value) {
            setText(value instanceof TransactionType type ? type.name() : "");
        }

        @Override
        protected void colorize(Object value) {
            if (value instanceof TransactionType type) {
                setForeground(type == TransactionType.BUY ? Theme.gain() : Theme.loss());
            }
        }
    }

    /** Date and time, for example 21 Dec, 14:05:09. */
    static class TimeCell extends BaseCell {
        private static final long serialVersionUID = 1L;
        private static final DateTimeFormatter FORMAT =
                DateTimeFormatter.ofPattern("dd MMM, HH:mm:ss", Locale.ENGLISH);

        @Override
        protected void setValue(Object value) {
            setText(value instanceof LocalDateTime time ? time.format(FORMAT) : "");
        }
    }

    /** Price that briefly glows green or red when it has just changed. */
    static class PriceCell extends MoneyCell {
        private static final long serialVersionUID = 1L;
        private final transient MarketTableModel model;
        private transient Color overlay;

        PriceCell(MarketTableModel model) {
            this.model = model;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            int modelRow = table.convertRowIndexToModel(row);
            overlay = selected ? null : model.getFlash().overlay(model.getStockAt(modelRow).getSymbol());
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (overlay != null) {
                g.setColor(overlay);
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        }
    }

    /** A tiny line chart of the latest prices of a stock. */
    static class SparklineCell extends JPanel implements TableCellRenderer {
        private static final long serialVersionUID = 1L;
        private static final int POINTS = 30;
        private transient List<java.math.BigDecimal> history = List.of();
        private boolean rising = true;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            setBackground(selected ? table.getSelectionBackground() : table.getBackground());
            if (value instanceof Stock stock) {
                List<java.math.BigDecimal> all = stock.getHistory();
                history = all.subList(Math.max(0, all.size() - POINTS), all.size());
                rising = stock.getChangePercent() >= 0;
            } else {
                history = List.of();
            }
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (history.size() < 2) {
                return;
            }
            double min = Double.MAX_VALUE;
            double max = -Double.MAX_VALUE;
            for (java.math.BigDecimal v : history) {
                min = Math.min(min, v.doubleValue());
                max = Math.max(max, v.doubleValue());
            }
            double span = Math.max(max - min, 1e-9);
            int w = getWidth() - 24;
            int h = getHeight() - 16;
            Path2D path = new Path2D.Double();
            for (int i = 0; i < history.size(); i++) {
                double x = 12 + w * i / (double) (history.size() - 1);
                double y = 8 + h - (history.get(i).doubleValue() - min) / span * h;
                if (i == 0) {
                    path.moveTo(x, y);
                } else {
                    path.lineTo(x, y);
                }
            }
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(rising ? Theme.gain() : Theme.loss());
                g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(path);
            } finally {
                g2.dispose();
            }
        }
    }

    /** Gold star (filled when the stock is on the watchlist). */
    static class StarCell extends JPanel implements TableCellRenderer {
        private static final long serialVersionUID = 1L;
        private boolean on;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            setBackground(selected ? table.getSelectionBackground() : table.getBackground());
            on = Boolean.TRUE.equals(value);
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Path2D star = Sidebar.star(getWidth() / 2.0, getHeight() / 2.0, 8.5, 3.6);
                if (on) {
                    g2.setColor(Theme.AMBER);
                    g2.fill(star);
                } else {
                    g2.setColor(Theme.textSecondary());
                    g2.setStroke(new BasicStroke(1.3f));
                    g2.draw(star);
                }
            } finally {
                g2.dispose();
            }
        }
    }
}
