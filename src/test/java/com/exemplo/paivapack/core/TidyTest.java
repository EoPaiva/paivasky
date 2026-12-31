package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.Tidy.Box;
import com.exemplo.paivapack.core.Tidy.Change;
import com.exemplo.paivapack.core.Tidy.Plan;
import com.exemplo.paivapack.core.Tidy.Why;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TidyTest {
    private static Plan plan(Box... all) { return Tidy.of(List.of(all), 1000, 600, 8, 2, 12, Set.of()); }

    private static Box moved(String id, int x, int y) { return new Box(id, x, y, 200, 100, true); }

    private static Box still(String id, int x, int y) { return new Box(id, x, y, 200, 100, false); }

    @Test
    void whatIsFineStaysWhereItIs() {
        assertEquals(new Plan(List.of(), List.of()), plan(moved("a", 300, 300), still("b", 8, 8)));
    }

    @Test
    void goesToTheNearestFreeSpot() {
        // Cobre 20 pontos do vizinho de cima: basta descer
        assertEquals(List.of(new Change("a", 8, 110, Why.COVERS, "b")), plan(moved("a", 8, 88), still("b", 8, 8)).changes());
    }

    @Test
    void onlyThePlayersPanelMoves() {
        Plan p = plan(still("a", 8, 8), moved("b", 100, 50));
        assertEquals(List.of("b"), p.changes().stream().map(Change::id).toList());
    }

    @Test
    void almostAlignedIsAMistake() {
        assertEquals(List.of(new Change("a", 8, 120, Why.CROOKED, "b")), plan(moved("a", 15, 120), still("b", 8, 8)).changes());
        assertTrue(plan(moved("a", 40, 120), still("b", 8, 8)).changes().isEmpty(), "longe assim foi escolha");
        assertTrue(plan(moved("a", 15, 450), still("b", 8, 8)).changes().isEmpty(), "não são vizinhos");
    }

    @Test
    void keepsAMarginToTheEdge() {
        assertEquals(List.of(new Change("a", 792, 8, Why.OUT, "")), plan(moved("a", 800, 0)).changes());
    }

    @Test
    void whatThePlayerKeepsIsAnObstacle() {
        List<Box> all = List.of(moved("a", 8, 8), moved("b", 8, 50));
        assertEquals(List.of("b"), Tidy.of(all, 1000, 600, 8, 2, 12, Set.of("a")).changes().stream().map(Change::id).toList());
        assertEquals(List.of("a"), Tidy.of(all, 1000, 600, 8, 2, 12, Set.of("b")).changes().stream().map(Change::id).toList());
    }

    @Test
    void saysWhenThereIsNoRoom() {
        Plan p = plan(new Box("tudo", 0, 0, 1000, 600, false), moved("a", 300, 300));
        assertEquals(new Plan(List.of(), List.of("a")), p);
    }

    /** Em mil telas ao acaso: depois de aplicar, nada proposto cobre nada, e arrumar de novo não muda nada. */
    @Test
    void theResultIsAlwaysCleanAndStable() {
        Random random = new Random(7);
        int tidied = 0;
        for (int n = 0; n < 1000; n++) {
            List<Box> all = new ArrayList<>();
            all.add(new Box("placar", 800, 200, 200, 180, false));
            for (int i = 0; i < 6; i++) {
                int w = 80 + random.nextInt(160), h = 30 + random.nextInt(120);
                all.add(new Box("p" + i, random.nextInt(1000 - w), random.nextInt(600 - h), w, h, true));
            }
            Plan p = Tidy.of(all, 1000, 600, 8, 2, 12, Set.of());
            tidied += p.changes().size();
            List<Box> after = all.stream().map(b -> p.changes().stream().filter(c -> c.id().equals(b.id())).findFirst().map(c -> b.to(c.x(), c.y())).orElse(b)).toList();
            for (Box a : after) for (Box b : after) {
                if (a == b || p.stuck().contains(a.id()) || p.stuck().contains(b.id())) continue;
                assertFalse(a.over(b, 0), "tela " + n + ": " + a + " cobre " + b);
            }
            if (p.stuck().isEmpty()) assertEquals(List.of(), Tidy.of(after, 1000, 600, 8, 2, 12, Set.of()).changes(), "tela " + n + ": arrumar de novo mudou algo");
            for (Change c : p.changes()) {
                Box b = after.stream().filter(k -> k.id().equals(c.id())).findFirst().orElseThrow();
                assertTrue(b.x() >= 8 && b.y() >= 8 && b.x() + b.w() <= 992 && b.y() + b.h() <= 592, "tela " + n + ": " + b);
            }
        }
        assertTrue(tidied > 1000, "quase nada foi arrumado: " + tidied);
    }
}
