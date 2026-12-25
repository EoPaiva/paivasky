package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ZoomTest {
    private final Zoom zoom = new Zoom();

    @Test
    void comesCloserLittleByLittleAndGoesBack() {
        assertEquals(1, zoom.step(true, 4, 1000));
        double soon = zoom.step(true, 4, 1016);
        assertTrue(soon > 1 && soon < 4, "um quadro não chega lá: " + soon);
        long now = 1016;
        for (int i = 0; i < 60; i++) now = frame(now, true);
        assertEquals(4, zoom.step(true, 4, now + 16));
        for (int i = 0; i < 60; i++) now = frame(now, false);
        assertEquals(1, zoom.step(false, 4, now + 16));
    }

    private long frame(long now, boolean held) {
        zoom.step(held, 4, now + 16);
        return now + 16;
    }

    @Test
    void aLongPauseDoesNotJump() {
        zoom.step(true, 4, 1000);
        assertTrue(zoom.step(true, 4, 60_000) < 4);
    }

    @Test
    void theSecondTimeAlsoStartsFromTheNormalImage() {
        long now = 1000;
        for (int i = 0; i < 60; i++) now = frame(now, true);
        for (int i = 0; i < 60; i++) now = frame(now, false);
        assertEquals(1, zoom.shown());
        assertEquals(1, zoom.step(true, 4, now + 30_000), "o tempo parado contou como quadro");
        assertTrue(zoom.step(true, 4, now + 30_016) < 2);
    }

    @Test
    void theWheelStaysInsideTheLimits() {
        assertTrue(Zoom.wheel(4, 1) > 4 && Zoom.wheel(4, -1) < 4);
        assertEquals(Zoom.MOST, Zoom.wheel(Zoom.MOST, 5));
        assertEquals(Zoom.LEAST, Zoom.wheel(Zoom.LEAST, -5));
        assertEquals(4, Zoom.wheel(Zoom.wheel(4, 1), -1), 1e-9);
    }

    @Test
    void anglesShrinkByTheSizeOnScreen() {
        assertEquals(70, Zoom.angle(70, 1), 1e-4);
        assertEquals(Math.tan(Math.toRadians(35)) / 4, Math.tan(Math.toRadians(Zoom.angle(70, 4) / 2)), 1e-6);
    }
}
