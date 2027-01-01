package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SpotLifeTest {
    @Test
    void aSpotThatVanishedNearbyIsGone() {
        assertTrue(SpotLife.gone(3_001, 39, 10));
        assertFalse(SpotLife.gone(3_000, 39, 10), "o servidor ainda pode estar mandando");
        assertFalse(SpotLife.gone(60_000, 41, 10), "longe demais para saber");
    }

    /** Quem já o viu de 120 blocos devia vê-lo de 80: se não está lá, acabou. */
    @Test
    void whoSawItFromAfarKnowsSooner() {
        assertTrue(SpotLife.gone(3_001, 83, 120));
        assertFalse(SpotLife.gone(3_001, 85, 120));
    }

    @Test
    void nothingIsRememberedForever() {
        assertFalse(SpotLife.gone(300_000, 500, 10));
        assertTrue(SpotLife.gone(300_001, 500, 10));
    }

    @Test
    void theLabelSaysHowOldItIs() {
        Words.use("pt", "");
        assertEquals("+15 Sea Creature Chance", SpotLife.label("+15 Sea Creature Chance", 5_000));
        assertEquals("+15 Sea Creature Chance, visto há 1:20", SpotLife.label("+15 Sea Creature Chance", 80_000));
        assertEquals("Hotspot", SpotLife.label("", 0));
        Words.use("en", "");
        assertEquals("Hotspot, seen 0:06 ago", SpotLife.label("", 6_000));
        Words.use("pt", "");
    }
}
