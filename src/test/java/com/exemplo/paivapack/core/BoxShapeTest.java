package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class BoxShapeTest {
    @Test void onlyWhatFacesTheCamera() {
        // De frente e na mesma altura: uma face e as quatro linhas dela
        assertEquals(1, Integer.bitCount(BoxShape.faces(0, 0, 0, 1, 1, 1, 0.5, 0.5, -5)));
        assertEquals(4, BoxShape.edges(BoxShape.faces(0, 0, 0, 1, 1, 1, 0.5, 0.5, -5)).length);
        // De quina e por cima: três faces e nove linhas; as três do fundo somem
        int three = BoxShape.faces(0, 0, 0, 1, 1, 1, 5, 5, -5);
        assertEquals(3, Integer.bitCount(three));
        assertEquals(9, BoxShape.edges(three).length);
    }

    @Test void insideTheBoxShowsAll() {
        assertEquals(12, BoxShape.edges(BoxShape.faces(0, 0, 0, 1, 1, 1, 0.5, 0.5, 0.5)).length);
    }
}
