package com.codealpha.stocktrading.model;

import java.math.BigDecimal;

/** Read-only row for the portfolio table: a holding combined with the current market price. */
public record HoldingView(
        String symbol,
        String name,
        int quantity,
        BigDecimal averageCost,
        BigDecimal lastPrice,
        BigDecimal invested,
        BigDecimal currentValue,
        BigDecimal pnl,
        double pnlPercent) {
}
