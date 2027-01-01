package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.CritterMarks.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CritterMarksTest {
    private static String row(int own, int which) {
        return (shown(own, which, false, false) ? "1" : "0") + (shown(own, which, true, false) ? "1" : "0") + (shown(own, which, false, true) ? "1" : "0") + (shown(own, which, true, true) ? "1" : "0");
    }

    /** Nem falta nem rende, só falta, só rende, as duas coisas. */
    @Test
    void whatEachFilterShows() {
        assertEquals("0101", row(FILTER, NEEDED));
        assertEquals("0111", row(FILTER, NEEDED_AND_PAID));
        assertEquals("0011", row(FILTER, PAID));
        assertEquals("1111", row(FILTER, ALL));
        for (int which = 0; which < 4; which++) {
            assertEquals("1111", row(ALWAYS, which));
            assertEquals("0000", row(NEVER, which));
        }
    }

    @Test
    void whatPaysCountsHowManySpawn() {
        // 7 Foxtrots a 100 rendem mais que 1 Wumpa a 600
        assertEquals(List.of("Foxtrot", "Wumpa"), best(n -> Map.of("Foxtrot", 100.0, "Wumpa", 600.0).getOrDefault(n, 0.0), 0));
        assertEquals(7 * 1.5025 * 100, run(SafariList.named("Foxtrot"), 100, 0), 1e-6);
        assertEquals(7 * (150.25 + 2 * 10), run(SafariList.named("Foxtrot"), 100, 10), 1e-6);
        assertEquals(1.5025 * 600 + 32 * 10, run(SafariList.named("Wumpa"), 600, 10), 1e-6);
        // A essência muda a ordem
        assertEquals("Wumpa", best(n -> Map.of("Bluebird", 110.0, "Wumpa", 600.0).getOrDefault(n, 0.0), 30).getFirst());
        assertEquals("Bluebird", best(n -> Map.of("Bluebird", 110.0, "Wumpa", 600.0).getOrDefault(n, 0.0), 0).getFirst());
    }

    @Test
    void onlyTenAndOnlyWithAPrice() {
        assertEquals(10, best(n -> 100, 0).size());
        assertFalse(best(n -> n.equals("Rockmite") ? 1e9 : 100, 0).contains("Rockmite"));
        assertEquals(List.of(), best(n -> 0, 50));
        assertEquals(List.of(), best(n -> Double.NaN, 50));
    }

    @Test
    void theColorsGoAround() {
        Integer now = null;
        for (int color : COLORS) assertEquals(color, now = next(now));
        assertNull(next(now));
        assertEquals(COLORS.getFirst(), next(0x123456), "uma cor de fora da lista recomeça");
    }

    @Test
    void factoryChoicesAreTheOriginalOnes() {
        Config c = new Config();
        assertEquals(ALWAYS, CritterMarks.pick(c, "Hideyho"));
        assertEquals(ALWAYS, CritterMarks.pick(c, CritterMarks.REWARD));
        assertEquals(CritterMarks.FILTER, CritterMarks.pick(c, "Foxtrot"));
        // Quem tira o Hideyho do "sempre" continua com ele fora depois de reabrir o jogo
        CritterMarks.choose(c, "Hideyho", CritterMarks.FILTER);
        c.fill();
        assertEquals(CritterMarks.FILTER, CritterMarks.pick(c, "Hideyho"));
        CritterMarks.choose(c, "Hideyho", ALWAYS);
        assertTrue(c.critterShow.isEmpty());
        assertEquals(2, c.safariStyle.tag);
        assertTrue(c.safariStyle.moundGlow && c.safariStyle.noGlow.isEmpty() && c.safariStyle.boxed.isEmpty());
        assertEquals(java.util.Set.of("Litterbug"), c.safariStyle.nameless);
        assertEquals(0x55FF55, CritterMarks.placeColor("nest"));
        assertEquals(0xFF2F00, CritterMarks.dropColor("Wriggleworm"));
    }

    @Test
    void aStrangeFileIsCleaned() {
        Config c = new Config();
        c.critterShow = new java.util.LinkedHashMap<>();
        c.critterShow.put("Foxtrot", ALWAYS);
        c.critterShow.put("Gemzie", NEVER);
        c.critterShow.put("Wumpa", 77);
        c.critterShow.put("Polaris", null);
        c.critterShow.put("Vaca", ALWAYS);
        c.critterShow.put(null, ALWAYS);
        String place = PLACES.iterator().next();
        c.critterColors = new java.util.LinkedHashMap<>();
        c.critterColors.put("Foxtrot", 0xFF123456);
        c.critterColors.put(place, 0x00FF00);
        c.critterColors.put("Gemzie", null);
        c.critterColors.put("Vaca", 1);
        c.fill();
        assertEquals(Map.of("Foxtrot", ALWAYS, "Gemzie", NEVER), c.critterShow);
        assertEquals(Map.of("Foxtrot", 0x123456, place, 0x00FF00), c.critterColors);
        c.critterShow = null;
        c.critterColors = null;
        c.fill();
        assertTrue(c.critterShow.isEmpty() && c.critterColors.isEmpty());
    }

    /** A cor vem da comida, e não do texto dela, que muda com a língua. */
    @Test void eachFoodHasItsColor() {
        assertEquals(List.of(0xFFFF00, 0xFF0000, 0x00FF00), java.util.Arrays.stream(ScrappyFoods.Food.values()).map(CritterMarks::foodColor).toList());
    }
}
