package com.codealpha.stocktrading.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/**
 * Helpers for money values. All amounts in the application are {@link BigDecimal} with
 * two decimals (never double), so rounding errors can not creep into the balance.
 */
public final class Money {

    public static final BigDecimal ZERO = new BigDecimal("0.00");
    private static final String RUPEE = "\u20B9";

    private Money() {
    }

    public static BigDecimal of(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal of(String value) {
        return new BigDecimal(value.trim()).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal scale(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    /** Example: 1000000 becomes "₹10,00,000.00" (Indian digit grouping). */
    public static String format(BigDecimal value) {
        return format(value.doubleValue(), 2);
    }

    public static String format(double value, int decimals) {
        BigDecimal rounded = BigDecimal.valueOf(Math.abs(value)).setScale(decimals, RoundingMode.HALF_UP);
        String plain = rounded.toPlainString();
        int dot = plain.indexOf('.');
        String integerPart = dot < 0 ? plain : plain.substring(0, dot);
        String fraction = dot < 0 ? "" : plain.substring(dot);
        boolean negative = value < 0 && rounded.signum() != 0;   // never print "-₹0.00"
        return (negative ? "-" : "") + RUPEE + groupIndian(integerPart) + fraction;
    }

    /**
     * Indian digit grouping: the last three digits form one group, all earlier digits are grouped
     * in pairs (1000000 becomes 10,00,000). Done by hand because the JDK's locale data for
     * "en-IN" is not available on every installation.
     */
    static String groupIndian(String digits) {
        int length = digits.length();
        if (length <= 3) {
            return digits;
        }
        String lastThree = digits.substring(length - 3);
        String rest = digits.substring(0, length - 3);
        StringBuilder grouped = new StringBuilder();
        int firstGroup = rest.length() % 2 == 0 ? 2 : 1;
        grouped.append(rest, 0, firstGroup);
        for (int i = firstGroup; i < rest.length(); i += 2) {
            grouped.append(',').append(rest, i, i + 2);
        }
        return grouped.append(',').append(lastThree).toString();
    }

    /** Like {@link #format(BigDecimal)} but always shows a sign: "+₹1,250.00" / "-₹300.00". */
    public static String formatSigned(BigDecimal value) {
        String text = format(value);
        return value.signum() > 0 ? "+" + text : text;
    }

    /** Example: 2.5 becomes "+2.50%". */
    public static String formatPercent(double percent) {
        String text = String.format(Locale.ROOT, "%.2f%%", Math.abs(percent));
        if (percent > 0.004) {
            return "+" + text;
        }
        if (percent < -0.004) {
            return "-" + text;
        }
        return text;
    }
}
