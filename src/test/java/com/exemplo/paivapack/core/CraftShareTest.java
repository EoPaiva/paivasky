package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class CraftShareTest {
    private final Map<String, Cofl.Recipe> recipes = new HashMap<>(Map.of(
            "DRILL", new Cofl.Recipe(List.of(new Cofl.Part("MIXTURE", 3), new Cofl.Part("PLATE", 1)), 1),
            "CHAMBER", new Cofl.Recipe(List.of(new Cofl.Part("MIXTURE", 1)), 1),
            "PLATE", new Cofl.Recipe(List.of(new Cofl.Part("MIXTURE", 2)), 1)));

    private Function<Map<String, Long>, CraftPlan> goal(String id, long amount) {
        return have -> CraftPlan.of(id, amount, recipes::get, have, recipes::containsKey, part -> true);
    }

    @Test
    void sharesTheSameThingBetweenTheGoals() {
        CraftShare s = CraftShare.of(Map.of("MIXTURE", 10L, "PLATE", 1L), List.of(goal("DRILL", 1), goal("CHAMBER", 5)));
        assertEquals(8, s.kept("MIXTURE"));
        assertEquals(2, s.free("MIXTURE"));
        assertEquals(List.of(0, 1), s.users("MIXTURE"));
        assertEquals(List.of(0), s.users("PLATE"));
        assertEquals(0, s.free("PLATE"));
        assertFalse(s.partial());
    }

    @Test
    void theFirstOfTheListComesFirst() {
        Map<String, Long> have = Map.of("MIXTURE", 6L, "PLATE", 1L);
        CraftShare drill = CraftShare.of(have, List.of(goal("DRILL", 1), goal("CHAMBER", 5)));
        assertTrue(drill.plans().get(0).ready());
        assertEquals(Map.of("MIXTURE", 2L), drill.plans().get(1).missing(), "só sobraram três para as câmaras");
        CraftShare chamber = CraftShare.of(have, List.of(goal("CHAMBER", 5), goal("DRILL", 1)));
        assertTrue(chamber.plans().get(0).ready());
        assertEquals(Map.of("MIXTURE", 2L), chamber.plans().get(1).missing());
        assertEquals(0, chamber.free("MIXTURE"));
    }

    @Test
    void countsWhatIsUsedInsideAPart() {
        CraftShare s = CraftShare.of(Map.of("MIXTURE", 10L), List.of(goal("DRILL", 1)));
        assertEquals(5, s.kept("MIXTURE"), "três na broca e duas na placa que falta");
        assertEquals(5, s.free("MIXTURE"));
    }

    @Test
    void aRecipeThatDidNotArriveKeepsNothingAndSaysSo() {
        CraftShare s = CraftShare.of(Map.of("MIXTURE", 10L), List.of(goal("NOT_YET", 1), goal("CHAMBER", 1)));
        assertTrue(s.partial());
        assertEquals(9, s.free("MIXTURE"));
        assertEquals(List.of(1), s.users("MIXTURE"));
    }

    @Test
    void whatNobodyUsesIsFree() {
        CraftShare s = CraftShare.of(Map.of("COAL", 64L), List.of(goal("CHAMBER", 1)));
        assertEquals(0, s.kept("COAL"));
        assertEquals(64, s.free("COAL"));
        assertTrue(s.users("COAL").isEmpty());
        assertTrue(CraftShare.NONE.users("COAL").isEmpty());
        assertTrue(s.same(CraftShare.of(Map.of("COAL", 64L), List.of(goal("CHAMBER", 1)))));
        assertFalse(s.same(CraftShare.of(Map.of("COAL", 63L), List.of(goal("CHAMBER", 1)))));
    }
}
