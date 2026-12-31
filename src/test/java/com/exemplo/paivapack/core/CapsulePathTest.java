package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class CapsulePathTest {
    /** Os pontos que a referência mediu. */
    @Test
    void theMeasuredCurve() {
        assertEquals(0, CapsulePath.fall(0));
        assertEquals(0, CapsulePath.fall(0.8));
        assertEquals(-0.290, CapsulePath.fall(5), 0.001);
        assertEquals(-1.277, CapsulePath.fall(10), 0.001);
        assertEquals(-2.963, CapsulePath.fall(15), 0.001);
        assertEquals(-21.858, CapsulePath.fall(40), 0.001);
    }

    @Test
    void onlyEverFalls() { for (int i = 1; i <= CapsulePath.REACH; i++) assertTrue(CapsulePath.fall(i) <= CapsulePath.fall(i - 1)); }
}
