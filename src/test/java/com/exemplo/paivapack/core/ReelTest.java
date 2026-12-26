package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class ReelTest {
    private static final List<String> OTHERS = List.of("a", "b", "c", "d");

    @Test
    void itAlwaysStopsOnWhatDropped() {
        for (int seed = 0; seed < 300; seed++) {
            Reel<String> reel = new Reel<>("caiu", OTHERS, new Random(seed));
            assertEquals("caiu", reel.winner());
            assertEquals("caiu", reel.all().get((int) Math.round(reel.at(1))), "parou no vizinho");
            assertEquals(Reel.BEFORE, reel.at(2), 1e-9, "não se ajeitou no meio");
            assertEquals(Reel.BEFORE + Reel.AFTER + 1, reel.all().size());
        }
    }

    @Test
    void itOnlyGoesForwardAndSlowsDown() {
        Reel<String> reel = new Reel<>("caiu", OTHERS, new Random(3));
        assertEquals(0, reel.at(0), 1e-9);
        assertEquals(0, reel.at(-1), 1e-9);
        double before = 0, step = Double.MAX_VALUE;
        for (int i = 1; i <= 100; i++) {
            double now = reel.at(i / 100.0);
            assertTrue(now >= before, "voltou para trás");
            assertTrue(now - before <= step + 1e-9, "acelerou no meio");
            step = now - before;
            before = now;
        }
    }

    @Test
    void theDropIsNotShownTwiceInARow() {
        List<String> with = List.of("caiu", "a", "b", "c", "d", "e");
        int twice = 0;
        for (int seed = 0; seed < 200; seed++) if (new Reel<>("caiu", with, new Random(seed)).all().get(Reel.BEFORE - 1).equals("caiu")) twice++;
        assertTrue(twice < 3, "ao lado dele mesmo " + twice + " vezes");
    }

    @Test
    void oneOtherItemIsEnough() {
        Reel<String> reel = new Reel<>("caiu", List.of("a"), new Random(1));
        assertNotEquals("caiu", reel.all().getFirst());
    }
}
