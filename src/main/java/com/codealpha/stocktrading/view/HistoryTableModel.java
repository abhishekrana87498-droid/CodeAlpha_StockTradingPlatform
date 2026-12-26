package com.codealpha.stocktrading.view;

import com.codealpha.stocktrading.model.Transaction;
import com.codealpha.stocktrading.model.TransactionType;

import javax.swing.table.AbstractTableModel;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Table model of the History tab (every executed order, newest first). */
public class HistoryTableModel extends AbstractTableModel {

    private static final long serialVersionUID = 1L;
    private static final String[] COLUMNS = {"Time", "Type", "Symbol", "Qty", "Price", "Total", "Realized P/L"};

    private transient List<Transaction> rows = new ArrayList<>();

    public void setRows(List<Transaction> newRows) {
        this.rows = new ArrayList<>(newRows);
        fireTableDataChanged();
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
            case 0 -> LocalDateTime.class;
            case 1 -> TransactionType.class;
            case 3 -> Integer.class;
            case 4, 5, 6 -> BigDecimal.class;
            default -> String.class;
        };
    }

    @Override
    public Object getValueAt(int row, int column) {
        Transaction t = rows.get(row);
        return switch (column) {
            case 0 -> t.time();
            case 1 -> t.type();
            case 2 -> t.symbol();
            case 3 -> t.quantity();
            case 4 -> t.price();
            case 5 -> t.total();
            // A BUY books no profit, so the cell stays empty.
            case 6 -> t.type() == TransactionType.SELL ? t.realizedPnl() : null;
            default -> null;
        };
    }
}
