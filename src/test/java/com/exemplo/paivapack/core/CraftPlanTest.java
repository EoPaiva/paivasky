package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CraftPlanTest {
    private final Map<String, Cofl.Recipe> recipes = new HashMap<>();
    private final Map<String, Long> have = new HashMap<>();

    private void recipe(String id, int makes, Object... parts) {
        List<Cofl.Part> cells = new ArrayList<>();
        for (int i = 0; i < parts.length; i += 2) cells.add(new Cofl.Part((String) parts[i], (int) parts[i + 1]));
        recipes.put(id, new Cofl.Recipe(cells, makes));
    }

    private CraftPlan plan(String id, long amount, String... open) {
        return CraftPlan.of(id, amount, recipes::get, have, recipes::containsKey, List.of(open)::contains);
    }

    @Test
    void discountsWhatIsAlreadyThere() {
        recipe("SWORD", 1, "BLADE", 1, "ROD", 2, "BLADE", 1);
        have.put("ROD", 5L);
        CraftPlan p = plan("SWORD", 1);
        assertEquals(Map.of("BLADE", 2L), p.missing());
        assertEquals(2, p.steps().size());
        assertEquals(200, p.cost(id -> 100));
        assertFalse(p.ready());
    }

    @Test
    void opensOnlyWhatIsMissing() {
        recipe("SWORD", 1, "BLADE", 3);
        recipe("BLADE", 1, "IRON", 10);
        have.put("BLADE", 1L);
        have.put("IRON", 15L);
        CraftPlan p = plan("SWORD", 1, "BLADE");
        assertEquals(Map.of("IRON", 5L), p.missing());
        assertEquals(List.of(0, 1), p.steps().stream().map(CraftPlan.Step::depth).toList());
        assertEquals(20, p.steps().getLast().need());
        assertEquals(Map.of("BLADE", 2L), plan("SWORD", 1).missing());
    }

    @Test
    void theSameThingIsNotUsedTwice() {
        recipe("SWORD", 1, "IRON", 10, "BLADE", 1);
        recipe("BLADE", 1, "IRON", 10);
        have.put("IRON", 12L);
        assertEquals(Map.of("IRON", 8L), plan("SWORD", 1, "BLADE").missing());
    }

    @Test
    void aRecipeMayMakeMoreThanOne() {
        recipe("ARROWS", 4, "STICK", 1);
        assertEquals(Map.of("STICK", 3L), plan("ARROWS", 9).missing());
    }

    @Test
    void circlesEnd() {
        recipe("BLOCK", 1, "INGOT", 9);
        recipe("INGOT", 1, "BLOCK", 1);
        CraftPlan p = plan("BLOCK", 1, "INGOT", "BLOCK");
        assertEquals(Map.of("BLOCK", 9L), p.missing());
    }

    @Test
    void waitsForTheRecipe() {
        assertTrue(plan("SWORD", 1).waiting());
        assertFalse(plan("SWORD", 1).ready());
        recipe("SWORD", 1, "BLADE", 1);
        CraftPlan p = CraftPlan.of("SWORD", 1, recipes::get, have, id -> true, id -> true); // a da lâmina ainda não chegou
        assertFalse(p.waiting());
        assertEquals(Map.of("BLADE", 1L), p.missing());
        assertFalse(p.steps().getFirst().open());
    }

    @Test
    void progressFollowsTheValue() {
        recipe("SWORD", 1, "DUST", 100, "GEM", 1);
        CraftPlan nothing = plan("SWORD", 1);
        have.put("GEM", 1L);
        assertEquals(0.9, CraftPlan.progress(plan("SWORD", 1), nothing, id -> id.equals("GEM") ? 900 : 1), 1e-9);
        have.put("DUST", 100L);
        assertEquals(1, CraftPlan.progress(plan("SWORD", 1), nothing, id -> 0), 1e-9);
        assertTrue(plan("SWORD", 1).ready());
    }

    @Test
    void aRecipeTooBigIsNeverReady() {
        List<Object> parts = new ArrayList<>();
        for (int i = 0; i < 201; i++) {
            parts.add("PART_" + i);
            parts.add(1);
            if (i < 200) have.put("PART_" + i, 1L);
        }
        recipe("HUGE", 1, parts.toArray());
        CraftPlan p = plan("HUGE", 1);
        assertTrue(p.cut());
        assertFalse(p.ready(), "a peça 201 falta e não coube na conta");
        CraftPlan nothing = CraftPlan.of("HUGE", 1, recipes::get, Map.of(), recipes::containsKey, id -> false);
        assertEquals(0.99, CraftPlan.progress(p, nothing, id -> 1), 1e-9);
    }

    @Test
    void aRecipeThatFitsIsNotCut() {
        List<Object> parts = new ArrayList<>();
        for (int i = 0; i < 200; i++) {
            parts.add("PART_" + i);
            parts.add(1);
            have.put("PART_" + i, 1L);
        }
        recipe("BIG", 1, parts.toArray());
        assertFalse(plan("BIG", 1).cut());
        assertTrue(plan("BIG", 1).ready());
    }

    @Test
    void countsWhatHasNoPrice() {
        recipe("SWORD", 1, "IRON", 10, "SOUL", 1, "CORE", 1);
        have.put("CORE", 1L);
        assertEquals(1, plan("SWORD", 1).unpriced(id -> id.equals("IRON") ? 5 : 0));
        assertEquals(0, plan("SWORD", 1).unpriced(id -> 5));
    }
}
