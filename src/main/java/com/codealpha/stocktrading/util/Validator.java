package com.codealpha.stocktrading.util;

import com.codealpha.stocktrading.exception.TradingException;

import java.util.regex.Pattern;

/** Central place for input validation rules, so UI and service always agree. */
public final class Validator {

    /** Largest quantity allowed in one order. */
    public static final int MAX_QUANTITY = 100_000;

    private static final Pattern DIGITS = Pattern.compile("^\\d{1,9}$");
    private static final Pattern USER_NAME = Pattern.compile("^\\p{L}[\\p{L} .'-]{1,29}$");

    private Validator() {
    }

    /** Converts the text typed in the order dialog into a share quantity. */
    public static int parseQuantity(String raw) throws TradingException {
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty()) {
            throw new TradingException("Enter the number of shares.");
        }
        if (!DIGITS.matcher(value).matches()) {
            throw new TradingException("Quantity must be a whole number (no decimals, signs or letters).");
        }
        return checkQuantity(Long.parseLong(value));
    }

    public static int checkQuantity(long quantity) throws TradingException {
        if (quantity < 1) {
            throw new TradingException("Quantity must be at least 1 share.");
        }
        if (quantity > MAX_QUANTITY) {
            throw new TradingException("Quantity can not be more than " + MAX_QUANTITY + " shares per order.");
        }
        return (int) quantity;
    }

    public static String requireUserName(String raw) throws TradingException {
        String value = raw == null ? "" : raw.trim().replaceAll("\\s+", " ");
        if (!USER_NAME.matcher(value).matches()) {
            throw new TradingException("Name must be 2-30 characters: letters, spaces, '.', ''' and '-' only.");
        }
        return value;
    }
}
