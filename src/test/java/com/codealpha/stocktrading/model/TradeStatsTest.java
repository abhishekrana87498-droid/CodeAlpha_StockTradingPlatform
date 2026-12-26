package com.codealpha.stocktrading.model;

import com.codealpha.stocktrading.util.Money;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TradeStatsTest {

    private static Transaction tx(long id, TransactionType type, String pnl) {
        return new Transaction(id, LocalDateTime.of(2026, 12, 23, 9, 0), type, "TCS", 1,
                Money.of("100"), Money.of("100"), Money.of(pnl));
    }

    @Test
    void emptyListGivesZeroes() {
        TradeStats stats = TradeStats.of(List.of());
        assertEquals(0, stats.orders());
        assertEquals(0.0, stats.winRatePercent());
        assertNull(stats.bestTrade());
        assertNull(stats.worstTrade());
    }

    @Test
    void countsBuysSellsWinsAndExtremes() {
        TradeStats stats = TradeStats.of(List.of(
                tx(1, TransactionType.BUY, "0"),
                tx(2, TransactionType.SELL, "50.00"),
                tx(3, TransactionType.SELL, "-20.00"),
                tx(4, TransactionType.SELL, "10.00"),
                tx(5, TransactionType.BUY, "0")));
        assertEquals(5, stats.orders());
        assertEquals(2, stats.buys());
        assertEquals(3, stats.sells());
        assertEquals(2, stats.winningSells());
        assertEquals(66.666, stats.winRatePercent(), 0.01);
        assertEquals(0, Money.of("50.00").compareTo(stats.bestTrade()));
        assertEquals(0, Money.of("-20.00").compareTo(stats.worstTrade()));
    }

    @Test
    void buyOnlyHistoryHasNoSellStatistics() {
        TradeStats stats = TradeStats.of(List.of(tx(1, TransactionType.BUY, "0")));
        assertEquals(0, stats.sells());
        assertEquals(0.0, stats.winRatePercent());
        assertNull(stats.bestTrade());
    }
}
