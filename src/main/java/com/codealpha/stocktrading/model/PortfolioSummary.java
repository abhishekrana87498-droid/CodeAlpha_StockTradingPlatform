package com.codealpha.stocktrading.model;

import java.math.BigDecimal;

/**
 * Account totals shown on the dashboard cards.
 *
 * @param holdingsValue      current market value of all shares
 * @param investedAmount     money paid for the shares that are still held
 * @param unrealizedPnl      holdingsValue - investedAmount (profit on paper)
 * @param realizedPnl        profit already booked by selling
 * @param totalEquity        cash + holdingsValue
 * @param totalPnl           totalEquity - startingBalance
 * @param totalReturnPercent totalPnl as percentage of the starting balance
 */
public record PortfolioSummary(
        BigDecimal cash,
        BigDecimal holdingsValue,
        BigDecimal investedAmount,
        BigDecimal unrealizedPnl,
        BigDecimal realizedPnl,
        BigDecimal totalEquity,
        BigDecimal totalPnl,
        double totalReturnPercent,
        BigDecimal startingBalance,
        int holdingCount) {
}
