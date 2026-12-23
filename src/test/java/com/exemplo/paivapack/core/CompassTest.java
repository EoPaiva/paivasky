package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CompassTest {
    private static double[] trail(Compass c, double[] from, double[] to) {
        double far = Math.sqrt(Math.pow(to[0] - from[0], 2) + Math.pow(to[1] - from[1], 2) + Math.pow(to[2] - from[2], 2));
        double[] found = null;
        for (int i = 1; i <= Compass.PARTICLES; i++) {
            double[] at = new double[3];
            for (int a = 0; a < 3; a++) at[a] = from[a] + (to[a] - from[a]) / far * i * 0.5;
            double[] now = c.particle(at[0], at[1], at[2]);
            if (now != null) found = now;
        }
        return found;
    }

    @Test
    void twoUsesFindThePlace() {
        double[] goal = {700, 90, 300};
        double[] one = {600, 110, 250};
        double[] two = {620, 105, 330};
        Compass c = new Compass();
        assertTrue(c.use(one[0], one[1], one[2]));
        assertNull(trail(c, one, goal));
        assertTrue(c.waiting());
        assertFalse(c.use(602, 110, 250), "perto demais do primeiro");
        assertTrue(c.use(two[0], two[1], two[2]));
        assertNull(c.particle(900, 10, 900), "partícula de outra coisa");
        double[] found = trail(c, two, goal);
        assertNotNull(found);
        for (int i = 0; i < 3; i++) assertEquals(goal[i], found[i], 0.01);
        assertFalse(c.waiting());
    }

    @Test
    void parallelTrailsHaveNoAnswer() {
        Compass c = new Compass();
        c.use(0, 0, 0);
        trail(c, new double[] {0, 0, 0}, new double[] {100, 0, 0});
        c.use(0, 0, 20);
        assertNull(trail(c, new double[] {0, 0, 20}, new double[] {100, 0, 20}));
    }
}
