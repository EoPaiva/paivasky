package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class ShelfTest {
    @Test void piecesNeverOverlapNorTouch() {
        Shelf shelf = new Shelf(256);
        List<int[]> placed = new ArrayList<>();
        Random random = new Random(1);
        while (true) {
            int w = 4 + random.nextInt(20);
            int h = 4 + random.nextInt(20);
            if (!shelf.add(w, h)) break;
            int[] now = {shelf.x(), shelf.y(), w, h};
            assertTrue(now[0] + w < 256 && now[1] + h < 256);
            for (int[] p : placed) {
                assertTrue(now[0] > p[0] + p[2] - 1 + 1 || p[0] > now[0] + w - 1 + 1 || now[1] > p[1] + p[3] || p[1] > now[1] + h);
            }
            placed.add(now);
        }
        assertTrue(placed.size() > 150, "aproveita o espaço: " + placed.size());
    }

    @Test void tooBigIsRefusedAndClearStartsAgain() {
        Shelf shelf = new Shelf(64);
        assertFalse(shelf.add(80, 10));
        assertTrue(shelf.add(40, 40));
        assertFalse(shelf.add(40, 40));
        shelf.clear();
        assertTrue(shelf.add(40, 40));
        assertEquals(1, shelf.x());
    }
}
