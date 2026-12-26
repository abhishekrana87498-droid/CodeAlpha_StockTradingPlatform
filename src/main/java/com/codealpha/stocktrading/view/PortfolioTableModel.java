package com.codealpha.stocktrading.view;

import com.codealpha.stocktrading.model.HoldingView;

import javax.swing.table.AbstractTableModel;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Table model of the Portfolio tab (one row per owned stock). */
public class PortfolioTableModel extends AbstractTableModel {

    private static final long serialVersionUID = 1L;
    private static final String[] COLUMNS =
            {"Symbol", "Qty", "Avg Cost", "Last Price", "Invested", "Current Value", "P/L", "P/L %"};

    private transient List<HoldingView> rows = new ArrayList<>();

    public void setRows(List<HoldingView> newRows) {
        this.rows = new ArrayList<>(newRows);
        fireTableDataChanged();
    }

    public HoldingView getRowAt(int modelRow) {
        return rows.get(modelRow);
    }

    @Override
    public int getRowCount() {
        return rows.size();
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
            case 0 -> String.class;
            case 1 -> Integer.class;
            case 7 -> Double.class;
            default -> BigDecimal.class;
        };
    }

    @Override
    public Object getValueAt(int row, int column) {
        HoldingView v = rows.get(row);
        return switch (column) {
            case 0 -> v.symbol();
            case 1 -> v.quantity();
            case 2 -> v.averageCost();
            case 3 -> v.lastPrice();
            case 4 -> v.invested();
            case 5 -> v.currentValue();
            case 6 -> v.pnl();
            case 7 -> v.pnlPercent();
            default -> null;
        };
    }
}
