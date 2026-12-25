package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WatcherClockTest {
    private static final String WHO = "[BOSS] The Watcher: ";
    private final WatcherClock clock = new WatcherClock();

    @Test
    void itStartsWhenHeSpeaksAndNotAtTheDoor() {
        clock.hear("The BLOOD DOOR has been opened!", "F1", 0);
        assertFalse(clock.open());
        clock.hear(WHO + "Oh.. hello?", "F1", 100);
        assertTrue(clock.open() && clock.first() && !clock.sure());
        assertEquals(580, clock.left(100));
        clock.hear(WHO + "Ah, we meet again...", "F1", 200);
        assertEquals(480, clock.left(200), "a segunda fala não recomeça a conta");
    }

    @Test
    void theSecondWaveTellsTheRightMoment() {
        clock.hear(WHO + "Oh.. hello?", "F7", 1000);
        clock.hear(WHO + "Let's see how you can handle this.", "F7", 1000 + 26 * 20);
        assertTrue(clock.sure() && !clock.first());
        assertEquals(30 * 20 - 5 - 26 * 20, clock.left(1000 + 26 * 20));
        clock.hear(WHO + "You have proven yourself. You may pass.", "F7", 1900);
        assertTrue(clock.done());
        assertEquals(0, clock.left(1901));
        clock.clear();
        assertTrue(clock.first() && !clock.open());
    }

    @Test
    void heMovesEveryThreeSeconds() {
        long[][] all = {{15, 24}, {21, 24}, {22, 27}, {24, 27}, {25, 30}, {27, 30}, {28, 33}, {30, 33}, {31, 36}, {33, 36}};
        for (long[] a : all) assertEquals(a[1], WatcherClock.turn(a[0] * 20 + 3), a[0] + " segundos");
    }

    @Test
    void eachFloorHasItsUsualWait() {
        assertEquals(480, WatcherClock.usual("E"));
        assertEquals(580, WatcherClock.usual("F1"));
        assertEquals(420, WatcherClock.usual("M7"));
        assertEquals(480, WatcherClock.usual(""));
    }
}
