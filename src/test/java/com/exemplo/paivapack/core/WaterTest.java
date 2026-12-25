package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import org.junit.jupiter.api.Test;

class WaterTest {
    private static final String TABLE = "{\"1\":{\"012\":{\"gold\":[0,2.5],\"water\":[0],\"coal\":[1]}}}";

    private static List<String> order(Water w, long now) { return w.next(now).stream().map(p -> p.lever() + "@" + p.in()).toList(); }

    @Test
    void startsWithTheLeversThenTheWater() {
        Water w = Water.of(TABLE, 1, "012", List.of());
        assertEquals(List.of("GOLD@0", "WATER@0", "COAL@1000", "GOLD@2500"), order(w, 9000));
        w.pulled(Water.Lever.GOLD, 9000);
        assertEquals(List.of("WATER@0", "COAL@1000", "GOLD@2500"), order(w, 9500));
        w.pulled(Water.Lever.WATER, 10_000);
        assertEquals(List.of("COAL@600", "GOLD@2100"), order(w, 10_400));
        w.pulled(Water.Lever.COAL, 11_000);
        assertEquals(List.of("GOLD@1500"), order(w, 11_000));
    }

    @Test
    void aLeverAlreadyPulledChangesTheStart() {
        Water w = Water.of(TABLE, 1, "012", List.of(Water.Lever.GOLD, Water.Lever.COAL));
        assertEquals(List.of("COAL@0", "WATER@0", "COAL@1000", "GOLD@2500"), order(w, 0));
    }

    @Test
    void theWaterIsPulledTwiceInSomeBoards() {
        Water w = Water.of("{\"4\":{\"024\":{\"water\":[0,4.3],\"coal\":[8.6]}}}", 4, "024", List.of());
        w.pulled(Water.Lever.WATER, 1000);
        assertEquals(List.of("WATER@4300", "COAL@8600"), order(w, 1000));
        w.pulled(Water.Lever.WATER, 5300);
        assertEquals(List.of("COAL@4300"), order(w, 5300));
    }

    /** Cada água troca três portas. O que sobrou de um erro se conserta com mais uma, duas ou três. */
    @Test
    void anyDoorsLeftHaveAWay() {
        assertEquals("024", Water.doors("024"));
        assertNull(Water.doors(""));
        for (int mask = 1; mask < 32; mask++) {
            StringBuilder closed = new StringBuilder();
            for (int i = 0; i < 5; i++) if ((mask >> i & 1) == 1) closed.append(i);
            int left = mask;
            int flows = 0;
            while (left != 0) {
                StringBuilder now = new StringBuilder();
                for (int i = 0; i < 5; i++) if ((left >> i & 1) == 1) now.append(i);
                String three = Water.doors(now.toString());
                assertEquals(3, three.length());
                for (char c : three.toCharArray()) left ^= 1 << c - '0';
                flows++;
            }
            assertEquals(closed.length() == 3 ? 1 : closed.length() % 2 == 0 ? 2 : 3, flows, closed.toString());
        }
    }

    @Test
    void unknownDoors() { assertNull(Water.of(TABLE, 1, "999", List.of())); }
}
