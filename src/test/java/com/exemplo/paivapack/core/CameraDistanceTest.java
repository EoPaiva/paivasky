package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CameraDistanceTest {
    @Test void aloneTheChosenDistanceCounts() { assertEquals(8, CameraDistance.of(4, 4, 8)); }

    @Test void anotherModThatAlreadyChoseWins() {
        assertEquals(8, CameraDistance.of(8, 4, 8), "8 com 8 é 8, e não 16");
        assertEquals(6, CameraDistance.of(6, 4, 10));
    }

    @Test void ridingSomethingBigKeepsTheProportion() { assertEquals(12, CameraDistance.of(8, 8, 6)); }

    @Test void withoutAChoiceTheGameDecides() {
        assertEquals(4, CameraDistance.of(4, 4, 4));
        assertEquals(7, CameraDistance.of(7, 7, 4), "montado, o jogo já afasta mais");
    }
}
