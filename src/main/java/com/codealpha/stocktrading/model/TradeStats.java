package com.codealpha.stocktrading.model;

import java.math.BigDecimal;
import java.util.List;

/** Simple statistics about the executed orders, shown at the top of the History page. */
public record TradeStats(int orders, int buys, int sells, int winningSells, BigDecimal bestTrade,
                         BigDecimal worstTrade) {

    /** @param transactions all orders (any order of the list is fine) */
    public static TradeStats of(List<Transaction> transactions) {
        int buys = 0;
        int sells = 0;
        int wins = 0;
        BigDecimal best = null;
        BigDecimal worst = null;
        for (Transaction t : transactions) {
            if (t.type() == TransactionType.BUY) {
                buys++;
                continue;
            }
            sells++;
            BigDecimal pnl = t.realizedPnl();
            if (pnl.signum() > 0) {
                wins++;
            }
            best = best == null || pnl.compareTo(best) > 0 ? pnl : best;
            worst = worst == null || pnl.compareTo(worst) < 0 ? pnl : worst;
        }
        return new TradeStats(transactions.size(), buys, sells, wins, best, worst);
    }

    /** Share of sell orders that made a profit (0 to 100), or 0 when nothing was sold yet. */
    public double winRatePercent() {
        return sells == 0 ? 0.0 : wins() * 100.0 / sells;
    }

    private int wins() {
        return winningSells;
    }
}
