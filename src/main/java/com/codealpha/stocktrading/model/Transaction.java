package com.codealpha.stocktrading.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * One executed order. Immutable record, safe to share with the UI.
 *
 * @param realizedPnl profit or loss booked by this order (always 0 for a BUY)
 */
public record Transaction(
        long id,
        LocalDateTime time,
        TransactionType type,
        String symbol,
        int quantity,
        BigDecimal price,
        BigDecimal total,
        BigDecimal realizedPnl) {
}
