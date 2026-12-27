package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DropNewsTest {
    @Test void theLineHasTheValueAndTheTries() {
        DropNews heart = new DropNews("Warden Heart", "", "2x Warden Heart", 108_000_000);
        assertEquals("2x Warden Heart [+108m]", heart.text());
        assertEquals("2x Warden Heart [+108m] depois de 311", heart.with(" depois de 311").text());
    }

    @Test void withoutPriceItNeverShowsZero() {
        DropNews unknown = new DropNews("Baby Yeti", "EPIC", "Baby Yeti", 0);
        assertEquals("Baby Yeti!", unknown.text());
        assertEquals("Baby Yeti depois de 9", unknown.with(" depois de 9").text());
        assertEquals("", unknown.value(1));
    }

    @Test void theNumberClimbsToTheTotalAndStops() {
        DropNews heart = new DropNews("Warden Heart", "", "Warden Heart", 54_000_000);
        assertEquals("+0", heart.value(-1));
        assertEquals("+27m", heart.value(0.5));
        assertEquals("+54m", heart.value(3));
    }
}
