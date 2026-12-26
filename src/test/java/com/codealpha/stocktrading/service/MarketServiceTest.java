package com.codealpha.stocktrading.service;

import com.codealpha.stocktrading.model.Stock;
import com.codealpha.stocktrading.util.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MarketServiceTest {

    private static Stock stock(String symbol, String price) {
        return new Stock(symbol, symbol + " Ltd", "Test", Money.of(price), 0.003);
    }

    @Test
    void defaultCatalogHasManyStocks() {
        MarketService market = new MarketService();
        assertTrue(market.getStocks().size() >= 50);
        assertTrue(market.find("reliance").isPresent());
        assertFalse(market.find("DOES-NOT-EXIST").isPresent());
        assertFalse(market.find(null).isPresent());
    }

    @Test
    void pricesStayInsideSafeLimitsAndHistoryIsCapped() {
        Stock stock = stock("AAA", "100.00");
        MarketService market = new MarketService(List.of(stock), new Random(7));

        for (int i = 0; i < 5000; i++) {
            market.tick();
            BigDecimal price = stock.getPrice();
            assertTrue(price.compareTo(Money.of("1.00")) >= 0);
            assertTrue(price.compareTo(Money.of("33.00")) >= 0);   // anchor / 3
            assertTrue(price.compareTo(Money.of("300.00")) <= 0);  // anchor * 3
            assertEquals(2, price.scale());
        }
        assertEquals(Stock.HISTORY_SIZE, stock.getHistory().size());
    }

    @Test
    void pricesActuallyMove() {
        Stock stock = stock("AAA", "100.00");
        MarketService market = new MarketService(List.of(stock), new Random(3));
        for (int i = 0; i < 50; i++) {
            market.tick();
        }
        assertTrue(stock.getPrice().compareTo(Money.of("100.00")) != 0);
    }

    @Test
    void sameSeedGivesSameMarket() {
        Stock one = stock("AAA", "100.00");
        Stock two = stock("AAA", "100.00");
        MarketService a = new MarketService(List.of(one), new Random(42));
        MarketService b = new MarketService(List.of(two), new Random(42));
        for (int i = 0; i < 100; i++) {
            a.tick();
            b.tick();
        }
        assertEquals(0, one.getPrice().compareTo(two.getPrice()));
    }

    @Test
    void changeIsMeasuredFromThePreviousClose() {
        Stock stock = stock("AAA", "100.00");
        stock.updatePrice(Money.of("110.00"));
        assertEquals(0, Money.of("10.00").compareTo(stock.getChange()));
        assertEquals(10.0, stock.getChangePercent(), 0.0001);

        stock.startNewSession();
        assertEquals(0, Money.of("0.00").compareTo(stock.getChange()));
        assertEquals(0.0, stock.getChangePercent(), 0.0001);
    }

    @Test
    void restoredPricesAreAppliedAndBadOnesIgnored() {
        Stock aaa = stock("AAA", "100.00");
        Stock bbb = stock("BBB", "50.00");
        MarketService market = new MarketService(List.of(aaa, bbb), new Random(1));

        market.restorePrices(Map.of(
                "AAA", Money.of("123.45"),
                "BBB", new BigDecimal("-5"),
                "ZZZ", Money.of("10.00")));

        assertEquals(0, Money.of("123.45").compareTo(aaa.getPrice()));
        assertEquals(0, Money.of("50.00").compareTo(bbb.getPrice()));
        assertEquals(2, market.snapshotPrices().size());
    }
}
