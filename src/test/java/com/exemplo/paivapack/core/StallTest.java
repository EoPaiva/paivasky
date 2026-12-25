package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StallTest {
    private final Stall stall = new Stall();

    /** O vigia olha a cada meio segundo. @return em quantas dessas vezes ele pediu uma foto */
    private int look(long from, long to, long beat) {
        int photos = 0;
        for (long now = from; now <= to; now += 500) if (stall.due(now, beat)) photos++;
        return photos;
    }

    @Test
    void aShortStutterIsNotAFreeze() {
        assertEquals(0, look(0, 4500, 0));
        assertEquals(0, stall.ended(5000));
    }

    @Test
    void aFreezeIsPhotographedAFewTimesAndNotForever() {
        assertFalse(stall.due(0, 0));
        assertEquals(Stall.PHOTOS, look(500, 120_000, 0));
    }

    @Test
    void itTellsHowLongItTookWhenTheGameComesBack() {
        look(0, 8000, 0);
        assertFalse(stall.due(8500, 8400));
        assertEquals(8400, stall.ended(8400));
        assertEquals(0, stall.ended(8500), "avisa uma vez só");
        assertEquals(Stall.PHOTOS, look(9000, 60_000, 8500), "o próximo congelamento conta de novo");
    }

    @Test
    void whenTheWholeComputerStopsTheGameGetsTimeToComeBack() {
        look(0, 1000, 1000);
        assertEquals(0, stall.slept());
        assertFalse(stall.due(31_000, 1000), "o vigia também estava parado: não é o jogo preso");
        assertEquals(30_000, stall.slept());
        assertEquals(0, look(31_500, 35_500, 1000));
        assertTrue(look(36_000, 40_000, 1000) > 0, "o jogo não voltou depois da pausa");
    }
}
