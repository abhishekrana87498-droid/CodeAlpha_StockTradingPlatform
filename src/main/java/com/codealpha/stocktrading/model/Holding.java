package com.codealpha.stocktrading.model;

import com.codealpha.stocktrading.util.Money;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Shares of one stock owned by the user.
 * <p>
 * The class stores the <b>total money invested</b> instead of an average price. The average is
 * calculated on demand, so repeated buys and partial sells never accumulate rounding errors.
 */
public final class Holding {

    private final String symbol;
    private int quantity;
    private BigDecimal investedAmount;

    public Holding(String symbol, int quantity, BigDecimal investedAmount) {
        this.symbol = symbol;
        this.quantity = quantity;
        this.investedAmount = Money.scale(investedAmount);
    }

    public String getSymbol() {
        return symbol;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getInvestedAmount() {
        return investedAmount;
    }

    public BigDecimal getAverageCost() {
        if (quantity == 0) {
            return Money.ZERO;
        }
        return investedAmount.divide(BigDecimal.valueOf(quantity), 2, RoundingMode.HALF_UP);
    }

    public void addShares(int shares, BigDecimal price) {
        quantity += shares;
        investedAmount = investedAmount.add(price.multiply(BigDecimal.valueOf(shares)));
    }

    /**
     * Removes shares and returns their cost basis (the part of the invested money they represent).
     *
     * @throws IllegalArgumentException when more shares are removed than owned (callers check first)
     */
    public BigDecimal removeShares(int shares) {
        if (shares < 1 || shares > quantity) {
            throw new IllegalArgumentException("Cannot remove " + shares + " of " + quantity + " shares");
        }
        BigDecimal cost = shares == quantity
                ? investedAmount
                : investedAmount.multiply(BigDecimal.valueOf(shares))
                        .divide(BigDecimal.valueOf(quantity), 2, RoundingMode.HALF_UP);
        investedAmount = investedAmount.subtract(cost);
        quantity -= shares;
        return cost;
    }

    public Holding copy() {
        return new Holding(symbol, quantity, investedAmount);
    }
}
