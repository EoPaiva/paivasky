package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FiguresTest {
    @Test void everyFigureFillsAllItsPointsInsideTheFrame() {
        for (Figures.Kind kind : Figures.Kind.values()) {
            float[] p = Figures.points(kind, 900);
            assertEquals(900 * 4, p.length);
            for (int i = 0; i < p.length; i += 4) {
                String where = kind + " ponto " + i / 4;
                for (int k = 0; k < 3; k++) assertTrue(Math.abs(p[i + k]) <= 1.25F, where + ": " + p[i + k]);
                assertTrue(p[i + 3] > 0.2F && p[i + 3] <= 2, where + " apagado");
            }
        }
    }

    @Test void theSameFigureIsAlwaysTheSame() {
        assertArrayEquals(Figures.points(Figures.Kind.GEM, 300), Figures.points(Figures.Kind.GEM, 300));
    }
}
