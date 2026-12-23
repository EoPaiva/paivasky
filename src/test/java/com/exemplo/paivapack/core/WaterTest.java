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
    void unknownDoors() { assertNull(Water.of(TABLE, 1, "999", List.of())); }
}
