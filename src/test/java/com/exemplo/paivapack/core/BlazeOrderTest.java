package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BlazeOrderTest {
    @Test void aboveTheDoorTheWeakestGoesFirst() {
        assertArrayEquals(new int[] {1, 2, 0}, BlazeOrder.of(BlazeOrder.below(new double[] {75, 90, 112}), new long[] {900, 300, 600}));
    }

    @Test void belowTheDoorTheStrongestGoesFirst() {
        assertArrayEquals(new int[] {0, 2, 1}, BlazeOrder.of(BlazeOrder.below(new double[] {22, 41, 63}), new long[] {900, 300, 600}));
    }

    /** O primeiro andar da sala fica quase na altura da porta: um blaze sozinho do outro lado não vira a ordem. */
    @Test void mostOfThemDecide() {
        assertArrayEquals(new int[] {0, 2, 1}, BlazeOrder.of(BlazeOrder.below(new double[] {22, 41, 71}), new long[] {900, 300, 600}));
        assertArrayEquals(new int[] {1, 2, 0}, BlazeOrder.of(BlazeOrder.below(new double[] {67, 90, 112}), new long[] {900, 300, 600}));
    }

    @Test void nobodyLeft() { assertEquals(0, BlazeOrder.of(BlazeOrder.below(new double[0]), new long[0]).length); }

    @Test void theNameOfABlaze() {
        assertEquals(12_345, BlazeOrder.health("[Lv15] Blaze 12,345/12,345❤"));
        assertEquals(12_345, BlazeOrder.health("[Lv15] ♨ Blaze 45/12,345❤"), "vale a vida cheia, não a que sobrou");
        assertEquals(-1, BlazeOrder.health("[Lv15] Blaze 0/12,345❤"), "morto, o nome ainda fica um instante");
        assertEquals(-1, BlazeOrder.health("✯ Withermancer 1.2M❤"));
    }
}
