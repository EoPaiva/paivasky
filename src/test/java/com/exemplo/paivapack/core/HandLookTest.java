package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HandLookTest {
    @Test
    void theSwingCanGoAwayOnlyForShortbows() {
        HandLook h = new HandLook();
        assertTrue(h.swings(true));
        h.swing = HandLook.NO_SHORTBOW;
        assertFalse(h.swings(true));
        assertTrue(h.swings(false));
        h.swing = HandLook.NO_SWING;
        assertFalse(h.swings(false));
    }

    @Test
    void aFasterSwingTakesLessTicksButNeverNone() {
        HandLook h = new HandLook();
        assertEquals(6, h.ticks(6, 6));
        h.speed = 2;
        assertEquals(3, h.ticks(6, 6));
        h.speed = 0.5;
        assertEquals(12, h.ticks(6, 6));
        h.speed = 3;
        assertEquals(1, h.ticks(1, 6));
    }

    @Test
    void theSamePaceIgnoresHaste() {
        HandLook h = new HandLook();
        assertEquals(3, h.ticks(3, 6));
        h.steady = true;
        assertEquals(6, h.ticks(3, 6));
    }

    @Test
    void aBrokenFileGoesBackToNormal() {
        HandLook h = new HandLook();
        h.size = Double.NaN;
        h.x = 50;
        h.turnY = -900;
        h.swing = 9;
        h.speed = 0;
        h.arc = Double.POSITIVE_INFINITY;
        h.fix();
        assertEquals(1, h.size);
        assertEquals(2, h.x);
        assertEquals(-90, h.turnY);
        assertEquals(0, h.swing);
        assertEquals(0.4, h.speed);
        assertEquals(1, h.arc);
    }
}
