package com.exemplo.paivapack.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class MapLabelsTest {
    private final MapLabels labels = new MapLabels(0, 0, 200, 10);

    @Test
    void aFreeDotHasItsNameOnTheRight() {
        labels.dot(50, 50, 10);
        assertArrayEquals(new double[] {60, 45}, labels.place(50, 50, 40, 10));
    }

    @Test
    void theNameLeavesTheNeighbourDotAndNameAlone() {
        labels.dot(80, 50, 10);
        labels.dot(100, 50, 10);
        assertArrayEquals(new double[] {30, 45}, labels.place(80, 50, 40, 10), "à direita está o outro ponto");
        assertArrayEquals(new double[] {110, 45}, labels.place(100, 50, 40, 10));
        assertArrayEquals(new double[] {95, 63}, labels.place(115, 53, 40, 10), "à direita e à esquerda já há nomes");
    }

    @Test
    void theNameStaysInsideTheMap() {
        labels.dot(190, 50, 10);
        assertArrayEquals(new double[] {140, 45}, labels.place(190, 50, 40, 10));
    }
}
