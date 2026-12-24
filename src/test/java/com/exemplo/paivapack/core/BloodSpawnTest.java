package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BloodSpawnTest {
    @Test
    void theFirstWaveFliesSlower() {
        assertEquals(78, BloodSpawn.left(100, 100, true));
        assertEquals(38, BloodSpawn.left(100, 100, false));
        assertEquals(-2, BloodSpawn.left(100, 140, false));
    }

    @Test
    void eachFloorHasItsOwnWait() {
        assertEquals(480, BloodSpawn.move("E"));
        assertEquals(580, BloodSpawn.move("F1"));
        assertEquals(420, BloodSpawn.move("M7"));
        assertEquals(480, BloodSpawn.move(""));
    }
}
