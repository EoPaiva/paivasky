package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class FigureTest {
    @Test
    void itIsAsTallAsAPlayer() {
        double low = 9, high = 0;
        for (int i = 0; i < Figure.size(); i++) {
            double[] p = Figure.dot(i, 0, 0);
            low = Math.min(low, p[1]);
            high = Math.max(high, p[1]);
            assertTrue(Math.abs(p[0]) < 0.4 && Math.abs(p[2]) < 0.25);
        }
        assertTrue(low >= 0 && low < 0.1, "" + low);
        assertTrue(high > 1.7 && high <= 1.8, "" + high);
    }

    @Test
    void turningKeepsTheShape() {
        for (int i = 0; i < Figure.size(); i++) {
            double[] a = Figure.dot(i, 0, 0.4);
            double[] b = Figure.dot(i, Math.PI / 2, 0.4);
            assertEquals(a[2], b[0], 1e-9); // olhar para o X leva a frente para o X
            assertEquals(-a[0], b[2], 1e-9);
            assertEquals(a[1], b[1], 1e-9);
        }
    }

    @Test
    void theLegsMoveOppositeWays() {
        double left = 0, right = 0;
        for (int i = 0; i < Figure.size(); i++) {
            double[] still = Figure.dot(i, 0, 0);
            if (still[1] > 0.3) continue;
            double moved = Figure.dot(i, 0, 0.5)[2] - still[2];
            if (still[0] < 0) left += moved; else right += moved;
        }
        assertTrue(left * right < 0, left + " " + right);
    }
}
