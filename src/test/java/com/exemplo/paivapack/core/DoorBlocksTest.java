package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DoorBlocksTest {
    @Test
    void knowsTheDoorsBetweenTwoRooms() {
        assertTrue(DoorBlocks.door(-169, 69, -185), "o meio da porta entre as duas primeiras salas");
        assertTrue(DoorBlocks.door(-170, 72, -184));
        assertTrue(DoorBlocks.door(-185, 70, -168));
        assertFalse(DoorBlocks.door(-169, 73, -185), "acima da porta");
        assertFalse(DoorBlocks.door(-169, 68, -185), "o chão");
        assertFalse(DoorBlocks.door(-167, 70, -185), "já é a sala");
        assertFalse(DoorBlocks.door(-185, 70, -185), "o meio de uma sala");
        assertFalse(DoorBlocks.door(-169, 70, -169), "o canto entre quatro salas");
        assertFalse(DoorBlocks.door(-201, 70, -185), "fora do mapa");
        assertFalse(DoorBlocks.door(7, 70, -25), "fora do mapa");
    }

    @Test
    void knowsTheFourPillars() {
        assertEquals(0, DoorBlocks.pillar(46, 169, 41));
        assertEquals(1, DoorBlocks.pillar(49, 206, 62));
        assertEquals(2, DoorBlocks.pillar(97, 180, 68));
        assertEquals(3, DoorBlocks.pillar(100, 170, 44));
        assertEquals(-1, DoorBlocks.pillar(50, 180, 41));
        assertEquals(-1, DoorBlocks.pillar(46, 207, 41));
        assertEquals(-1, DoorBlocks.pillar(46, 168, 41));
    }
}
