package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BloodFlightTest {
    @Test
    void theHeadGoesStraightToWhereTheMobIsBorn() {
        BloodFlight f = new BloodFlight(0, 70, 0);
        for (int t = 100; t < 140; t++) f.see(0, 70, 0, t, false); // espera na mão dele
        assertNull(f.to());
        for (int i = 1; i <= 10; i++) f.see(0.24 * i, 70, 0.18 * i, 139 + i, false);
        assertArrayEquals(new double[] {11.9 * 0.8, 70, 11.9 * 0.6}, f.to(), 1e-6);
        assertEquals(38, f.left(140), "conta do primeiro movimento, e não de quando a cabeça apareceu");
        assertEquals(28, f.left(150));
    }

    @Test
    void theFirstWaveFliesSlowerAndFarther() {
        BloodFlight f = new BloodFlight(0, 70, 0);
        for (int i = 1; i <= 5; i++) f.see(0.2 * i, 70, 0, i, true);
        assertEquals(16.1, f.to()[0], 1e-6);
        assertEquals(78, f.left(1));
    }

    @Test
    void beingPutInPlaceIsNotTheThrow() {
        BloodFlight f = new BloodFlight(0, 70, 0);
        f.see(5, 70, 0, 1, false); // salto
        assertNull(f.to());
        f.see(5.3, 70, 0, 2, false); // um ajuste, e para
        for (int t = 3; t < 20; t++) f.see(5.3, 70, 0, t, false);
        assertNull(f.to());
        for (int i = 1; i <= 5; i++) f.see(5.3, 70, 0.3 * i, 19 + i, false);
        assertArrayEquals(new double[] {5.3, 70, 11.9}, f.to(), 1e-6);
        assertEquals(38, f.left(20));
    }

    @Test
    void followingTheWatcherIsNotTheThrow() {
        BloodFlight f = new BloodFlight(0, 70, 0);
        for (int i = 1; i <= 40; i++) f.see(0.03 * i, 70, 0, i, false);
        for (int i = 1; i <= 12; i++) f.see(1.2, 70, 0.31 * i, 40 + i, false);
        assertEquals(11.9, f.to()[2], 1e-6, "o voo começa de onde ela saiu da mão");
        assertEquals(1.2, f.to()[0], 1e-6);
        assertEquals(38, f.left(41));
    }

    @Test
    void itIsNotThrownTwice() {
        BloodFlight f = new BloodFlight(0, 70, 0);
        for (int i = 1; i <= 38; i++) f.see(0.31 * i, 70, 0, i, false);
        for (int t = 39; t < 60; t++) f.see(0.31 * 38, 70, 0, t, false);
        assertFalse(f.over(45));
        assertTrue(f.over(60));
    }
}
