package com.codealpha.stocktrading.view;

import com.codealpha.stocktrading.model.Stock;

import javax.swing.table.AbstractTableModel;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Table model of the Market and Watchlist pages. The rows are the live {@link Stock} objects, so a
 * price tick only needs {@link #update} to repaint the cells; the selection stays untouched.
 */
public class MarketTableModel extends AbstractTableModel {

    public static final int COL_STAR = 0;
    public static final int COL_SYMBOL = 1;
    public static final int COL_COMPANY = 2;
    public static final int COL_TREND = 3;
    public static final int COL_PRICE = 4;
    public static final int COL_CHANGE = 5;
    public static final int COL_HELD = 6;

    private static final long serialVersionUID = 1L;
    private static final String[] COLUMNS = {"", "Symbol", "Company", "Trend", "Price", "Change %", "You hold"};

    private transient List<Stock> stocks = List.of();
    private transient Map<String, Integer> held = Map.of();
    private transient Set<String> watch = Set.of();
    private final transient PriceFlash flash = new PriceFlash();

    public void update(List<Stock> newStocks, Map<String, Integer> newHeld, Set<String> newWatch) {
        boolean sameRows = newStocks.size() == stocks.size();
        this.stocks = newStocks;
        this.held = newHeld;
        this.watch = newWatch;
        flash.record(newStocks);
        if (sameRows) {
            fireTableRowsUpdated(0, Math.max(0, stocks.size() - 1));
        } else {
            fireTableDataChanged();
        }
    }

    PriceFlash getFlash() {
        return flash;
    }

    public Stock getStockAt(int modelRow) {
        return stocks.get(modelRow);
    }

    @Override
    public int getRowCount() {
        return stocks.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Class<?> getColumnClass(int column) {
        return switch (column) {
            case COL_STAR -> Boolean.class;
            case COL_TREND -> Stock.class;
            case COL_PRICE -> BigDecimal.class;
            case COL_CHANGE -> Double.class;
            case COL_HELD -> Integer.class;
            default -> String.class;
        };
    }

    @Override
    public Object getValueAt(int row, int column) {
        Stock s = stocks.get(row);
        return switch (column) {
            case COL_STAR -> watch.contains(s.getSymbol());
            case COL_SYMBOL -> s.getSymbol();
            case COL_COMPANY -> s.getName();
            case COL_TREND -> s;
            case COL_PRICE -> s.getPrice();
            case COL_CHANGE -> s.getChangePercent();
            case COL_HELD -> held.getOrDefault(s.getSymbol(), 0);
            default -> null;
        };
    }
}
