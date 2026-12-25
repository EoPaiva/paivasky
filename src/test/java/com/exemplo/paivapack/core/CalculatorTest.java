package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class CalculatorTest {
    @Test void solvesWhatIsTypedInTheSearch() {
        assertEquals("100", Calculator.typed("10x10"));
        assertEquals("100", Calculator.typed("10x10=?"));
        assertEquals("10", Calculator.typed("10*1=?"));
        assertEquals("10", Calculator.typed("10 * 1 ="));
        assertEquals("76,800,000", Calculator.typed("64*1.2m"));
        assertEquals("2.5", Calculator.typed("5/2"));
        assertEquals("0.3333", Calculator.typed("1/3"));
        assertEquals("30", Calculator.typed("(1+2)*10"));
        assertEquals("-5", Calculator.typed("5-10"));
        assertEquals("128", Calculator.typed("2st+0"));
        assertEquals("1,500", Calculator.typed("1.5k ="));
    }

    @Test void anItemNameIsNotASum() {
        for (String name : new String[] {"", "Hyperion", "64", "10m", "Looting 7", "3-day potion", "x", "Enchanted Book x2", "F7", "1/0"}) assertNull(Calculator.typed(name), name);
        assertFalse(Calculator.started("Looting 7"));
        assertFalse(Calculator.started("64"));
    }

    @Test void aHalfWrittenSumDoesNotSearch() {
        for (String half : new String[] {"10x", "10*", "10 +", "(10+", "10x10", "10x10=?"}) assertTrue(Calculator.started(half), half);
        assertNull(Calculator.typed("10x"));
    }
}
