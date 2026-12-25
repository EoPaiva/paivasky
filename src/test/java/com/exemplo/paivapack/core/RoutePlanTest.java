package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RoutePlanTest {
    private static DungeonData.Step step(String type, int x, int y, int z) {
        return new DungeonData.Step(null, null, null, null, null, null, type, new int[] {x, y, z});
    }

    private static DungeonData.Step opens(int x, int y, int z) {
        return new DungeonData.Step(null, null, null, new int[][] {{x, y, z}}, null, null, "interact", new int[] {x, y, z});
    }

    @Test void startsWhereThePlayerIs() {
        List<DungeonData.Step> line = List.of(step("interact", 0, 70, 0), step("interact", 10, 70, 0), step("interact", 20, 70, 0));
        assertArrayEquals(new int[] {0, 1, 2}, RoutePlan.order(line, new int[] {0, 1, 2}, -2, 70, 0));
        assertArrayEquals(new int[] {2, 1, 0}, RoutePlan.order(line, new int[] {0, 1, 2}, 25, 70, 0));
        assertArrayEquals(new int[] {2, 0}, RoutePlan.order(line, new int[] {0, 2}, 21, 70, 0), "só os que faltam");
    }

    @Test void theWholeWayCountsNotJustTheNearest() {
        // O mais perto é o da direita, mas começar por ele obriga a voltar tudo
        List<DungeonData.Step> s = List.of(step("interact", 5, 70, 0), step("interact", -6, 70, 0), step("interact", 14, 70, 0), step("interact", 30, 70, 0));
        assertArrayEquals(new int[] {1, 0, 2, 3}, RoutePlan.order(s, new int[] {0, 1, 2, 3}, 0, 70, 0));
    }

    @Test void theExitIsLastAndWhatOpensComesFirst() {
        List<DungeonData.Step> s = List.of(opens(10, 70, 0), step("item", 13, 70, 0), step("exit", 1, 70, 0));
        assertArrayEquals(new int[] {0, 1, 2}, RoutePlan.order(s, new int[] {0, 1, 2}, 15, 70, 0), "o item só aparece depois da alavanca");
        assertArrayEquals(new int[] {1, 2}, RoutePlan.order(s, new int[] {1, 2}, 0, 70, 0), "a alavanca já foi");
    }

    @Test void aBigRoomIsStillQuick() {
        java.util.ArrayList<DungeonData.Step> many = new java.util.ArrayList<>();
        int[] left = new int[18];
        for (int i = 0; i < 18; i++) {
            many.add(step("interact", i * 37 % 60, 70 + i % 5, i * 53 % 60));
            left[i] = i;
        }
        long t = System.nanoTime();
        int[] order = RoutePlan.order(many, left, 0, 70, 0);
        assertEquals(18, new HashSet<>(java.util.Arrays.stream(order).boxed().toList()).size());
        assertTrue(System.nanoTime() - t < 500_000_000L);
    }

    @Test void theRunFollowsThePlan() {
        RouteRun run = new RouteRun(List.of(step("interact", 0, 70, 0), step("interact", 10, 70, 0), step("interact", 20, 70, 0)));
        run.plan(22, 70, 0);
        assertEquals(20, run.current().at()[0]);
        assertEquals(0, run.index());
        assertTrue(run.clicked(20, 70, 0));
        run.plan(20, 70, 0);
        assertEquals(10, run.current().at()[0]);
        assertEquals(1, run.index());
        run.move(1);
        assertEquals(0, run.current().at()[0]);
        run.move(-1);
        assertEquals(10, run.current().at()[0], "a tecla volta ao que foi pulado");
        run.clicked(10, 70, 0);
        run.clicked(0, 70, 0);
        assertNull(run.current());
        assertEquals(3, run.index());
    }

    /** Um chão reto com uma parede no meio e uma passagem na ponta. */
    private static Walk.Blocks room(Set<Long> walls) {
        return (x, y, z) -> y < 70 || x < 0 || z < 0 || x > 20 || z > 20 || walls.contains(((long) x << 32) + z) && y < 74;
    }

    @Test void walksAroundTheWall() {
        Set<Long> walls = new HashSet<>();
        for (int z = 0; z < 20; z++) walls.add((10L << 32) + z);
        List<int[]> path = Walk.to(room(walls), new int[] {5, 70, 2}, List.of(new Walk.Goal(15, 70, 2, 0)), 20_000);
        assertNotNull(path);
        assertArrayEquals(new int[] {5, 70, 2}, path.getFirst());
        assertArrayEquals(new int[] {15, 70, 2}, path.getLast());
        assertTrue(path.stream().anyMatch(p -> p[0] == 10 && p[2] == 20), "tem que passar pela abertura");
        assertTrue(path.stream().noneMatch(p -> walls.contains(((long) p[0] << 32) + p[2])));
    }

    @Test void joinsTheRecordedPathWhereItPays() {
        // Entrar no caminho pronto pelo começo custaria mais do que ir ao meio dele
        List<Walk.Goal> goals = List.of(new Walk.Goal(0, 70, 20, 40), new Walk.Goal(10, 70, 10, 10), new Walk.Goal(20, 70, 0, 0));
        List<int[]> path = Walk.to(room(Set.of()), new int[] {8, 70, 10}, goals, 20_000);
        assertArrayEquals(new int[] {10, 70, 10}, path.getLast());
    }

    @Test void stepsUpOneAndDropsButDoesNotFly() {
        Walk.Blocks stairs = (x, y, z) -> z != 0 || x < 0 || x > 9 || y < 70 + (x < 5 ? x : 0);
        assertNotNull(Walk.to(stairs, new int[] {0, 70, 0}, List.of(new Walk.Goal(8, 70, 0, 0)), 5000));
        assertNull(Walk.to(stairs, new int[] {8, 70, 0}, List.of(new Walk.Goal(4, 74, 0, 0)), 5000), "quatro blocos de uma vez não dá");
    }

    @Test void cornersBecomeCurves() {
        List<double[]> square = List.of(new double[] {0, 0, 0}, new double[] {10, 0, 0}, new double[] {10, 0, 10});
        List<double[]> soft = Walk.soften(square);
        assertArrayEquals(square.getFirst(), soft.getFirst());
        assertArrayEquals(square.getLast(), soft.getLast());
        assertTrue(soft.size() > square.size());
        assertTrue(soft.stream().noneMatch(p -> p[0] == 10 && p[2] == 0), "o canto vivo sumiu");
    }
}
