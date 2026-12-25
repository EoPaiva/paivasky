package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LobbyDayTest {
    @Test void theClockBecomesADay() {
        assertEquals(0, LobbyDay.day(23_999));
        assertEquals(1, LobbyDay.day(24_000));
        assertEquals(18, LobbyDay.day(19 * 24_000 - 1));
        assertEquals(-1, LobbyDay.day(0), "sem relógio não há dia");
        assertEquals(-1, LobbyDay.day(60_240_000), "a data do SkyBlock não é a idade do lobby");
    }

    @Test void aDayIsTwentyMinutes() {
        assertEquals(20 * 60_000, LobbyDay.until(19, 18 * 24_000));
        assertEquals(0, LobbyDay.until(19, 20 * 24_000));
    }
}
