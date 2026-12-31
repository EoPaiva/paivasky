package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class GrindTest {
    @Test void withOrWithoutAStar() {
        assertTrue(Grind.is("✯ Skeleton Master 1.2M❤"));
        assertTrue(Grind.is("[Lv90] Skeleton Master 850k❤"));
        assertTrue(Grind.is("Skeleton Master"));
        for (String other : new String[] {"✯ Skeletor Prime 2M❤", "Skeleton Grunt 10k❤", "Skeleton Soldier 1❤", "Undead Skeleton 5❤", "Skeleton Masterful", ""}) assertFalse(Grind.is(other), other);
    }

    @Test void theHealthIsTheOneTheGameWrites() {
        assertEquals("1.2M❤", Grind.health("✯ Skeleton Master 1.2M❤"));
        assertEquals("850k❤", Grind.health("[Lv90] Skeleton Master 850k/2M❤"));
        assertEquals("", Grind.health("Skeleton Master"));
    }

    @Test void theLabelHasOnlyWhatWasAskedFor() {
        assertEquals("Skeleton Master  1.2M❤", Grind.label(true, true, "1.2M❤"));
        assertEquals("Skeleton Master", Grind.label(true, false, "1.2M❤"));
        assertEquals("1.2M❤", Grind.label(false, true, "1.2M❤"));
        assertEquals("Skeleton Master", Grind.label(true, true, ""));
        assertEquals("", Grind.label(false, false, "1.2M❤"));
    }

    @Test void onlyOnM7UnlessTheyWantItEverywhere() {
        assertTrue(Grind.floor("M7", true));
        for (String f : new String[] {"F7", "M6", ""}) {
            assertFalse(Grind.floor(f, true), f);
            assertTrue(Grind.floor(f, false), f);
        }
    }
}
