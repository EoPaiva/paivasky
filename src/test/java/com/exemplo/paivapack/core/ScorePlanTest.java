package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ScorePlanTest {
    private static ScorePlan plan(int base, int found, double percent, int need, int crypts, boolean mimic, int goal) {
        return ScorePlan.of(new ScorePlan.Facts(base, found, percent, need, crypts, mimic), goal);
    }

    @Test
    void cheapPointsFirst() {
        // 50 secrets no total, 25 achados: 20 pontos
        ScorePlan p = plan(260, 25, 50, 100, 1, true, 300);
        assertTrue(p.mimic());
        assertEquals(4, p.crypts());
        assertEquals(18, p.secrets()); // 260 + 2 + 4 = 266: faltam 34 pontos de secrets, ou 85%
        assertTrue(p.possible());
        assertEquals("18 secrets, 4 criptas, Mimic", p.text());
    }

    @Test
    void nothingLeft() {
        ScorePlan p = plan(265, 50, 100, 100, 5, false, 300);
        assertTrue(p.done());
        assertEquals("", p.text());
    }

    @Test
    void outOfReach() {
        ScorePlan p = plan(240, 25, 50, 100, 5, false, 300);
        assertFalse(p.possible());
        assertTrue(plan(240, 25, 50, 100, 5, false, 270).possible());
    }

    @Test
    void theFirstFloorsAskForLess() {
        ScorePlan p = plan(260, 3, 10, 30, 5, false, 300); // 30 no total, bastam 9
        assertEquals(6, p.secrets());
        assertTrue(p.possible());
    }

    @Test
    void unknownBeforeTheFirstSecret() { assertNull(plan(260, 0, 0, 100, 0, false, 300)); }
}
