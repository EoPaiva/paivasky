package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PriceWatchTest {
    @Test
    void waitsForTheSideThePriceIsOn() {
        PriceWatch cheaper = new PriceWatch("VALKYRIE", "Valkyrie", 450e6, 480e6);
        assertFalse(cheaper.reached(451e6));
        assertTrue(cheaper.reached(450e6));
        assertTrue(new PriceWatch("X", "X", 500, 400).reached(510));
        assertFalse(new PriceWatch("X", "X", 500, 400).reached(499));
        assertFalse(cheaper.reached(0), "sem preço não é de graça");
    }

    @Test
    void readsWrittenAmounts() {
        assertEquals(450e6, PriceWatch.read("450m"));
        assertEquals(1.2e9, PriceWatch.read(" 1.2B "));
        assertEquals(12_500, PriceWatch.read("12,500"));
        assertEquals(0, PriceWatch.read("barato"));
        assertEquals(0, PriceWatch.read("1.2.3m"));
    }
}
