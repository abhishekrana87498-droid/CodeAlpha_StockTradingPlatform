package com.codealpha.stocktrading.util;

import com.codealpha.stocktrading.exception.TradingException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidatorTest {

    @Test
    void validQuantitiesAreParsed() throws TradingException {
        assertEquals(1, Validator.parseQuantity("1"));
        assertEquals(25, Validator.parseQuantity(" 25 "));
        assertEquals(100_000, Validator.parseQuantity("100000"));
        assertEquals(7, Validator.parseQuantity("007"));
    }

    @Test
    void invalidQuantitiesAreRejected() {
        String[] bad = {"", "   ", "abc", "0", "-5", "+5", "2.5", "1e3", "5 0", "5,000", "100001",
                "99999999999", "\u0967\u0968"};
        for (String input : bad) {
            assertThrows(TradingException.class, () -> Validator.parseQuantity(input), "input '" + input + "'");
        }
        assertThrows(TradingException.class, () -> Validator.parseQuantity(null));
    }

    @Test
    void userNameRules() throws TradingException {
        assertEquals("Abhishek Rana", Validator.requireUserName("  Abhishek   Rana "));
        assertEquals("D'Souza-Khan Jr.", Validator.requireUserName("D'Souza-Khan Jr."));
        assertThrows(TradingException.class, () -> Validator.requireUserName("A"));
        assertThrows(TradingException.class, () -> Validator.requireUserName("Name,With,Commas"));
        assertThrows(TradingException.class, () -> Validator.requireUserName("<script>"));
        assertThrows(TradingException.class, () -> Validator.requireUserName(null));
    }
}
