package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class OddsTest {
    @Test
    void theTextNeverLies() {
        Words.use("pt", "");
        assertEquals("63,40%", Odds.percent(Odds.some(0.01, 100)));
        assertEquals("36,60%", Odds.percent(Odds.none(0.01, 100)));
        assertEquals("1,00%", Odds.percent(0.01));
        assertEquals("0,1067%", Odds.percent(0.001067));
        assertEquals("0,02%", Odds.percent(0.0002));
        assertEquals("0,10%", Odds.percent(0.001));
        assertEquals("mais de 99,99%", Odds.percent(0.99999));
        assertEquals("menos de 0,0001%", Odds.percent(1e-9));
        assertEquals("1 em 937", Odds.oneIn(0.001067));
        assertEquals("1 em 2,5", Odds.oneIn(0.4));
    }

    @Test
    void theMeterAtMostTriplesUntilItGuarantees() {
        assertEquals(0.001, Odds.metered(0.001, 0, 100), 0);
        assertEquals(0.002, Odds.metered(0.001, 50, 100), 1e-15);
        assertEquals(0.00298, Odds.metered(0.001, 99, 100), 1e-12);
        assertEquals(1, Odds.metered(0.001, 100, 100), 0);
    }

    @Test
    void aHundredMissesAtOnePercent() {
        assertEquals(0.633968, Odds.some(0.01, 100), 0.0000005);
        assertEquals(0.366032, Odds.none(0.01, 100), 0.0000005);
    }

    @Test
    void theChanceCanChangeOnEachTry() {
        assertEquals(0.28, Odds.some(List.of(0.1, 0.2)), 1e-12);
        assertEquals(1, Odds.some(List.of(0.1, 0.2, 1.0)), 0);
        assertEquals(0, Odds.some(List.of()), 0);
    }

    @Test
    void howManyTriesUntil() {
        assertArrayEquals(new long[] {69, 230, 299, 459}, new long[] {Odds.tries(0.01, 0.5), Odds.tries(0.01, 0.9), Odds.tries(0.01, 0.95), Odds.tries(0.01, 0.99)});
        assertEquals(1, Odds.tries(1, 0.99));
        assertEquals(1, Odds.tries(0.5, 0.5));
        assertEquals(-1, Odds.tries(0, 0.5), "sem chance nenhuma não há número que baste");
        for (double p : new double[] {0.3, 0.007, 1e-6}) for (double q : new double[] {0.5, 0.9, 0.95, 0.99}) {
            long n = Odds.tries(p, q);
            assertTrue(Odds.some(p, n) >= q - 1e-12 && Odds.some(p, n - 1) < q, p + " " + q + " " + n);
        }
    }

    @Test
    void theEdges() {
        assertEquals(0, Odds.some(0.3, 0), 0);
        assertEquals(1, Odds.none(0, 1_000_000), 0);
        assertEquals(1, Odds.some(1, 1), 0);
        assertEquals(0, Odds.none(1, 5), 0);
        assertEquals(1e-9, Odds.some(1e-12, 1000), 1e-15, "chance minúscula não vira zero");
        for (double bad : new double[] {-0.1, 1.1, Double.NaN, Double.POSITIVE_INFINITY}) assertThrows(IllegalArgumentException.class, () -> Odds.some(bad, 3));
        assertThrows(IllegalArgumentException.class, () -> Odds.some(0.1, -1));
        assertThrows(IllegalArgumentException.class, () -> Odds.tries(0.1, 1));
    }

    @Test
    void readsHowPeopleWrite() {
        assertEquals(0.01, Odds.read("1 em 100"), 1e-15);
        assertEquals(0.01, Odds.read("1 in 100"), 1e-15);
        assertEquals(0.01, Odds.read("1/100"), 1e-15);
        assertEquals(0.0025, Odds.read("0,25%"), 1e-15);
        assertEquals(0.0025, Odds.read("0.25 %"), 1e-15);
        assertEquals(1 / 1500.0, Odds.read("1 em 1.500"), 1e-15);
        assertEquals(1 / 12.5, Odds.read("1 em 12,5"), 1e-15);
        assertEquals(1, Odds.read("100%"), 0);
        assertEquals(0, Odds.read("0%"), 0);
        for (String bad : new String[] {"", "abc", "-1%", "101%", "1 em 0", "3 em 2", "0,5", "1 em", "%"}) assertEquals(-1, Odds.read(bad), "'" + bad + "'");
    }
}
