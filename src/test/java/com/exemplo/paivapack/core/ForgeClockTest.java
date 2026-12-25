package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ForgeClockTest {
    private static final long NOW = 1_800_000_000_000L;
    private static final long MINUTE = 60_000;
    private final Notebook book = new Notebook();

    private void tab(long now, String... lines) {
        String[] all = new String[lines.length + 1];
        all[0] = "Forges:";
        for (int i = 0; i < lines.length; i++) all[i + 1] = " " + (i + 1) + ") " + lines[i];
        ForgeClock.read(book, TabInfo.parse(List.of(all)).forges(), now);
    }

    private long end() { return ForgeClock.all(book).getFirst().getValue(); }

    @Test
    void remembersWhenItEnds() {
        tab(NOW, "Refined Diamond: 2h 3m");
        assertEquals(NOW + 124 * MINUTE, end());
        tab(NOW + 40_000, "Refined Diamond: 2h 2m"); // o minuto virou: agora se sabe a hora certa
        assertEquals(NOW + 40_000 + 123 * MINUTE, end());
        tab(NOW + 70_000, "Refined Diamond: 2h 2m");
        assertEquals(NOW + 40_000 + 123 * MINUTE, end());
    }

    @Test
    void tellsOnceEvenFarFromTheMines() {
        tab(NOW, "Refined Diamond: 5m", "Drill Motor: 1d 2h");
        ForgeClock.read(book, List.of(), NOW + MINUTE); // outra ilha: o Tab não tem forjas
        assertTrue(ForgeClock.done(book, NOW + 5 * MINUTE).isEmpty());
        assertEquals(List.of("Refined Diamond"), ForgeClock.done(book, NOW + 6 * MINUTE));
        assertTrue(ForgeClock.done(book, NOW + 7 * MINUTE).isEmpty());
        tab(NOW + 8 * MINUTE, "Refined Diamond: Ready!", "Drill Motor: 1d 1h");
        assertTrue(ForgeClock.done(book, NOW + 9 * MINUTE).isEmpty());
    }

    @Test
    void whatWasReadyBeforeIsNotNews() {
        tab(NOW, "Refined Diamond: Ready!");
        assertTrue(ForgeClock.done(book, NOW + MINUTE).isEmpty());
        tab(NOW, "Refined Diamond: 30m"); // tirou e pôs outro igual
        assertEquals(NOW + 31 * MINUTE, end());
    }

    @Test
    void finishingEarlyTellsAtOnce() {
        tab(NOW, "Refined Diamond: 30m");
        tab(NOW + MINUTE, "Refined Diamond: Ready!");
        assertEquals(List.of("Refined Diamond"), ForgeClock.done(book, NOW + MINUTE));
    }

    @Test
    void forgetsWhatWasTaken() {
        tab(NOW, "Refined Diamond: 30m", "Drill Motor: 2h");
        tab(NOW + MINUTE, "EMPTY", "Drill Motor: 1h 59m");
        assertEquals(List.of("Drill Motor"), ForgeClock.all(book).stream().map(e -> e.getKey()).toList());
    }
}
