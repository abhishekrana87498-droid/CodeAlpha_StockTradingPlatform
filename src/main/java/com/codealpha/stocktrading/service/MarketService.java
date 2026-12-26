package com.codealpha.stocktrading.service;

import com.codealpha.stocktrading.model.Stock;
import com.codealpha.stocktrading.util.Money;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

/**
 * Simulated stock market. Every call to {@link #tick()} moves each price by a small random step
 * (a "random walk"). A gentle pull towards the stock's anchor price and hard limits keep the
 * prices realistic, so a long session never produces absurd values.
 */
public class MarketService {

    private static final double MEAN_REVERSION = 0.002;
    private static final double MAX_STEP = 0.02;
    private static final BigDecimal MIN_PRICE = Money.of("1.00");

    private final Map<String, Stock> stocks = new LinkedHashMap<>();
    private final Random random;

    public MarketService(List<Stock> initialStocks, Random random) {
        for (Stock stock : initialStocks) {
            stocks.put(stock.getSymbol(), stock);
        }
        this.random = random;
    }

    public MarketService() {
        this(StockCatalog.defaultStocks(), new Random());
    }

    public List<Stock> getStocks() {
        return List.copyOf(stocks.values());
    }

    public Optional<Stock> find(String symbol) {
        if (symbol == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(stocks.get(symbol.trim().toUpperCase(Locale.ROOT)));
    }

    /** Moves every price by one random step. */
    public void tick() {
        for (Stock stock : stocks.values()) {
            double anchor = stock.getAnchorPrice().doubleValue();
            double current = stock.getPrice().doubleValue();

            double pull = (anchor - current) / anchor * MEAN_REVERSION;
            double shock = clamp(random.nextGaussian() * stock.getVolatility(), -MAX_STEP, MAX_STEP);
            double next = clamp(current * (1.0 + pull + shock), anchor / 3.0, anchor * 3.0);

            BigDecimal price = Money.of(next);
            if (price.compareTo(MIN_PRICE) < 0) {
                price = MIN_PRICE;
            }
            stock.updatePrice(price);
        }
    }

    /**
     * Restores the prices saved in an earlier session. Unknown symbols and invalid prices are
     * ignored. The restored price also becomes the new "previous close".
     */
    public void restorePrices(Map<String, BigDecimal> saved) {
        for (Map.Entry<String, BigDecimal> entry : saved.entrySet()) {
            Stock stock = stocks.get(entry.getKey());
            BigDecimal price = entry.getValue();
            if (stock != null && price != null && price.signum() > 0) {
                stock.updatePrice(price);
            }
        }
        for (Stock stock : stocks.values()) {
            stock.startNewSession();
        }
    }

    /** Current price of every stock, used when saving. */
    public Map<String, BigDecimal> snapshotPrices() {
        Map<String, BigDecimal> prices = new LinkedHashMap<>();
        for (Stock stock : stocks.values()) {
            prices.put(stock.getSymbol(), stock.getPrice());
        }
        return prices;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
