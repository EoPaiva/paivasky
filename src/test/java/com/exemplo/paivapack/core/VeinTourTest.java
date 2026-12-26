package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class VeinTourTest {
    private static final MineMap MAP = MineMap.load();

    private static int go(VeinTour tour, String ore, int node, double away, long now) {
        int[] at = MAP.floor(node);
        return tour.plan(MAP, ore, at[0] + 0.5 + away, at[1], at[2] + 0.5, now);
    }

    @Test
    void theTunnelsHaveEveryOreOfTheCommissions() {
        assertEquals(List.of("Mithril", "Tungsten", "Umber", "Amber Gemstone", "Amethyst Gemstone", "Aquamarine Gemstone", "Citrine Gemstone", "Jade Gemstone", "Onyx Gemstone",
                "Peridot Gemstone", "Ruby Gemstone", "Sapphire Gemstone", "Topaz Gemstone"), MAP.ores());
        assertEquals(56, MAP.veins("Umber").size());
        assertTrue(MAP.veins("Opal Gemstone").isEmpty());
        assertTrue(MAP.tunnels().size() > 300 && MAP.tunnels().stream().allMatch(w -> MAP.floor(w[0])[2] > 190 && MAP.floor(w[1])[2] > 190) && MAP.ground(4).stream().allMatch(n -> MAP.floor(n)[2] <= 190));
    }

    @Test
    void aMinedVeinRestsBeforeItIsTheGoalAgain() {
        VeinTour tour = new VeinTour();
        List<Integer> jade = MAP.veins("Jade Gemstone");
        int first = go(tour, "Jade Gemstone", jade.getFirst(), 30, 0);
        assertTrue(jade.contains(first));
        assertFalse(tour.mining());
        assertEquals(first, go(tour, "Jade Gemstone", first, 20, 1000), "o destino não muda no caminho");
        assertEquals(first, go(tour, "Jade Gemstone", first, 1, 2000));
        assertTrue(tour.mining());
        assertEquals(first, go(tour, "Jade Gemstone", first, 10, 30_000), "andando em volta do veio, ainda é ele");
        assertEquals(VeinTour.REST, tour.left(first, 30_000), "o descanso conta de quando se sai");
        int second = go(tour, "Jade Gemstone", first, 15, 31_000);
        assertNotEquals(first, second);
        assertFalse(tour.mining());
        assertEquals(0, tour.left(first, 90_001));
        assertEquals(-1, tour.plan(MAP, "Opal Gemstone", 0, 128, 300, 0));
    }

    @Test
    void walkingPastAnotherVeinDoesNotChangeTheGoal() {
        VeinTour tour = new VeinTour();
        List<Integer> jade = MAP.veins("Jade Gemstone");
        int goal = go(tour, "Jade Gemstone", jade.getFirst(), 30, 0);
        for (int v : jade) if (v != goal) {
            assertEquals(goal, go(tour, "Jade Gemstone", v, 8, 1000), "ao lado de outro, o destino continua");
            assertEquals(0, tour.left(v, 1000), "a oito blocos ele não foi minerado");
        }
    }

    @Test
    void theTourVisitsAllAndThenTheOneThatFillsFirst() {
        VeinTour tour = new VeinTour();
        List<Integer> onyx = MAP.veins("Onyx Gemstone");
        Set<Integer> seen = new HashSet<>();
        int[] start = MAP.floor(onyx.getFirst());
        long now = 0;
        int goal = tour.plan(MAP, "Onyx Gemstone", start[0] + 25, start[1], start[2], now);
        int first = goal;
        for (int i = 0; i < onyx.size(); i++) {
            assertTrue(seen.add(goal), "voltou a um que descansa");
            go(tour, "Onyx Gemstone", goal, 0, now += 1000);
            goal = go(tour, "Onyx Gemstone", goal, 15, now += 1000);
        }
        assertEquals(new HashSet<>(onyx), seen);
        assertEquals(first, goal, "todos descansando: o que enche primeiro");
        tour.forget();
        assertEquals(0, tour.left(first, now));
    }
}
