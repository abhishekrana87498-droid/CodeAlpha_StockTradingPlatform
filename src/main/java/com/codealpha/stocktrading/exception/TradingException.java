package com.codealpha.stocktrading.exception;

/**
 * Thrown when an order or input is not allowed: bad quantity, not enough cash,
 * selling shares that are not owned, unknown stock symbol ...
 * Checked on purpose, so the caller must decide how to show the message to the user.
 */
public class TradingException extends Exception {

    private static final long serialVersionUID = 1L;

    public TradingException(String message) {
        super(message);
    }
}
