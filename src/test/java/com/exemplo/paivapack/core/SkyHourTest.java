package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SkyHourTest {

    @Test void readsWordsAndNumbers() {
        assertEquals(18_000, SkyHour.read("Meia-Noite"));
        assertEquals(1000, SkyHour.read(" day "));
        assertEquals(0, SkyHour.read("0"));
        assertEquals(23_999, SkyHour.read("23999"));
        assertEquals(-1, SkyHour.read("24000"));
        assertEquals(-1, SkyHour.read("99999"));
        assertEquals(-1, SkyHour.read("ontem"));
        assertEquals(-1, SkyHour.read(""));
    }
}
