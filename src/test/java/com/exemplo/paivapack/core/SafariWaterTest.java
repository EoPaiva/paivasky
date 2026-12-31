package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class SafariWaterTest {
    private static final int BLUE = 0xFF336699;
    private final SafariWater water = new SafariWater(60, 0, 100, 50);

    @Test
    void eachBiomeHasItsOwn() {
        assertEquals(0x99336699, water.color(BLUE, 5, 70, 5), "Forest");
        assertEquals(0x00336699, water.color(BLUE, -100, 70, 5), "Cavern");
        assertEquals(BLUE, water.color(BLUE, -100, 70, -5), "Icy");
        assertEquals(0x80336699, water.color(BLUE, 5, 70, -5), "Haunted");
        assertEquals(BLUE, water.color(BLUE, 500, 70, 5), "fora do Safari");
        // Na divisa vale o meio do bloco
        assertEquals(0x80336699, water.color(BLUE, 5, 70, -1));
        assertEquals(0x99336699, water.color(BLUE, 5, 70, 0));
    }

    @Test
    void neverMoreSolidThanItWas() {
        assertEquals(0x08336699, water.color(0x08336699, 5, 70, 5));
        assertEquals(0x00336699, new SafariWater(-5, 0, 0, 0).color(BLUE, 5, 70, 5));
        assertEquals(BLUE, new SafariWater(900, 0, 0, 0).color(BLUE, 5, 70, 5));
    }

    @Test
    void aSolidOneKeepsItsFog() {
        assertTrue(water.changes(SafariList.Biome.FOREST));
        assertFalse(water.changes(SafariList.Biome.ICY));
        assertFalse(water.changes(null));
    }

    @Test
    void onlyRealChangesRebuildTheWorld() {
        assertEquals(new SafariWater(60, 0, 100, 50), water);
        assertNotEquals(new SafariWater(60, 0, 100, 51), water);
        assertNotEquals(new SafariWater(60, 5, 100, 50), water);
    }
}
