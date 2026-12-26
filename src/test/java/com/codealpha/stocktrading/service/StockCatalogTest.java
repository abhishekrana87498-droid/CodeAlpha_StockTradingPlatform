package com.codealpha.stocktrading.service;

import com.codealpha.stocktrading.model.Stock;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StockCatalogTest {

    @Test
    void catalogHasAtLeastFiftyStocks() {
        assertTrue(StockCatalog.defaultStocks().size() >= 50);
    }

    @Test
    void symbolsAreUniqueAndPricesAreValid() {
        List<Stock> stocks = StockCatalog.defaultStocks();
        Set<String> symbols = new HashSet<>();
        for (Stock stock : stocks) {
            assertTrue(symbols.add(stock.getSymbol()), "duplicate symbol " + stock.getSymbol());
            assertTrue(stock.getPrice().signum() > 0, stock.getSymbol() + " needs a positive price");
            assertTrue(stock.getSymbol().matches("[A-Z0-9]{2,12}"), "odd symbol " + stock.getSymbol());
        }
        assertEquals(stocks.size(), symbols.size());
    }

    @Test
    void marketServiceUsesTheWholeCatalog() {
        assertEquals(StockCatalog.defaultStocks().size(), new MarketService().getStocks().size());
    }
}
