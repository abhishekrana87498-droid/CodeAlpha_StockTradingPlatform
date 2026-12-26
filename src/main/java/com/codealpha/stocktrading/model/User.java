package com.codealpha.stocktrading.model;

import com.codealpha.stocktrading.exception.TradingException;
import com.codealpha.stocktrading.util.Money;

import java.math.BigDecimal;
import java.util.Objects;

/** The trader: name, virtual cash balance and the profit already booked by selling. */
public final class User {

    private final String name;
    private final BigDecimal startingBalance;
    private BigDecimal cash;
    private BigDecimal realizedProfit;

    public User(String name, BigDecimal startingBalance) {
        this(name, startingBalance, startingBalance, Money.ZERO);
    }

    public User(String name, BigDecimal startingBalance, BigDecimal cash, BigDecimal realizedProfit) {
        this.name = Objects.requireNonNull(name, "name");
        this.startingBalance = Money.scale(startingBalance);
        this.cash = Money.scale(cash);
        this.realizedProfit = Money.scale(realizedProfit);
    }

    public String getName() {
        return name;
    }

    public BigDecimal getStartingBalance() {
        return startingBalance;
    }

    public BigDecimal getCash() {
        return cash;
    }

    public BigDecimal getRealizedProfit() {
        return realizedProfit;
    }

    /** Takes money out of the balance (used when buying). */
    public void debit(BigDecimal amount) throws TradingException {
        if (amount.signum() <= 0) {
            throw new TradingException("Amount must be positive.");
        }
        if (cash.compareTo(amount) < 0) {
            throw new TradingException("Insufficient funds: this order needs " + Money.format(amount)
                    + " but only " + Money.format(cash) + " is available.");
        }
        cash = cash.subtract(amount);
    }

    /** Adds money to the balance (used when selling). */
    public void credit(BigDecimal amount) {
        cash = cash.add(amount);
    }

    public void addRealizedProfit(BigDecimal profit) {
        realizedProfit = realizedProfit.add(profit);
    }

    public User copy() {
        return new User(name, startingBalance, cash, realizedProfit);
    }
}
