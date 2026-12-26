package com.codealpha.stocktrading.model;

import com.codealpha.stocktrading.util.Money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * A tradable stock with a simulated live price.
 * <p>
 * The object is mutable (the price changes on every market tick) and is only touched from the
 * Swing event thread, so no extra locking is needed.
 */
public final class Stock {

    /** How many recent prices are kept for the price chart. */
    public static final int HISTORY_SIZE = 120;

    private final String symbol;
    private final String name;
    private final String sector;
    private final BigDecimal anchorPrice;
    private final double volatility;
    private final Deque<BigDecimal> history = new ArrayDeque<>();

    private BigDecimal price;
    private BigDecimal previousClose;

    /**
     * @param anchorPrice the "fair" price the simulation slowly drifts back to
     * @param volatility  typical size of one price move (0.002 = 0.2 % per tick)
     */
    public Stock(String symbol, String name, String sector, BigDecimal anchorPrice, double volatility) {
        this.symbol = symbol;
        this.name = name;
        this.sector = sector;
        this.anchorPrice = Money.scale(anchorPrice);
        this.volatility = volatility;
        this.price = this.anchorPrice;
        this.previousClose = this.anchorPrice;
        this.history.addLast(this.anchorPrice);
    }

    public String getSymbol() {
        return symbol;
    }

    public String getName() {
        return name;
    }

    public String getSector() {
        return sector;
    }

    public BigDecimal getAnchorPrice() {
        return anchorPrice;
    }

    public double getVolatility() {
        return volatility;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public BigDecimal getPreviousClose() {
        return previousClose;
    }

    /** Sets a new live price and appends it to the chart history. */
    public void updatePrice(BigDecimal newPrice) {
        this.price = Money.scale(newPrice);
        history.addLast(this.price);
        while (history.size() > HISTORY_SIZE) {
            history.removeFirst();
        }
    }

    /** Makes the current price the new reference for "change since open". */
    public void startNewSession() {
        this.previousClose = price;
    }

    /** Price change since the session started (positive = gain). */
    public BigDecimal getChange() {
        return price.subtract(previousClose);
    }

    public double getChangePercent() {
        if (previousClose.signum() == 0) {
            return 0.0;
        }
        return getChange().divide(previousClose, 6, RoundingMode.HALF_UP).doubleValue() * 100.0;
    }

    /** Copy of the recent prices, oldest first. */
    public List<BigDecimal> getHistory() {
        return List.copyOf(history);
    }

    @Override
    public String toString() {
        return symbol + " @ " + price;
    }
}
