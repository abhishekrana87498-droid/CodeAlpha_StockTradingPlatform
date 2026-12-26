package com.codealpha.stocktrading.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MoneyTest {

    @Test
    void valuesAreRoundedToTwoDecimals() {
        assertEquals("10.13", Money.of(10.125).toPlainString());
        assertEquals("0.30", Money.of("0.3").toPlainString());
        assertEquals("100.00", Money.scale(new BigDecimal("99.999")).toPlainString());
    }

    @Test
    void formattingUsesRupeeSignAndIndianGrouping() {
        assertEquals("\u20B91,00,000.00", Money.format(new BigDecimal("100000")));
        assertEquals("\u20B910,00,000.00", Money.format(Money.of("1000000")));
        assertEquals("\u20B92,850.10", Money.format(Money.of("2850.10")));
        assertEquals("\u20B9999.00", Money.format(Money.of("999")));
        assertEquals("\u20B91,000.00", Money.format(Money.of("1000")));
        assertEquals("\u20B912,34,567.89", Money.format(Money.of("1234567.89")));
        assertEquals("\u20B91,23,45,678.00", Money.format(Money.of("12345678")));
        assertEquals("\u20B91,00,00,00,000.00", Money.format(Money.of("1000000000")));
        assertEquals("\u20B910,05,000", Money.format(1005000.0, 0));
        assertEquals("-\u20B9300.00", Money.format(Money.of("-300")));
        assertEquals("\u20B90.00", Money.format(0.001, 2));
    }

    @Test
    void signedFormatting() {
        assertEquals("+\u20B91,250.00", Money.formatSigned(Money.of("1250")));
        assertEquals("-\u20B9300.00", Money.formatSigned(Money.of("-300")));
        assertEquals("\u20B90.00", Money.formatSigned(Money.ZERO));
        assertEquals("+2.50%", Money.formatPercent(2.5));
        assertEquals("-0.75%", Money.formatPercent(-0.75));
        assertEquals("0.00%", Money.formatPercent(0.0));
    }
}
