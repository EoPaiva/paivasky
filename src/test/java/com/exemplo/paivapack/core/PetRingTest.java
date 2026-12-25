package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class PetRingTest {
    @Test void theMenuHoldsTwentyEightPets() {
        int[] slots = IntStream.range(0, 90).filter(PetRing::holds).toArray();
        assertEquals(28, slots.length);
        assertEquals(10, slots[0]);
        assertEquals(43, slots[27]);
    }

    @Test void pagesNeverGoBelowOne() {
        assertEquals(1, PetRing.pages(0));
        assertEquals(1, PetRing.pages(9));
        assertEquals(2, PetRing.pages(10));
        assertEquals(4, PetRing.pages(28));
    }

    @Test void theDirectionOfTheMouseChooses() {
        assertEquals(0, PetRing.at(0, -100, 4, 40), "alto");
        assertEquals(1, PetRing.at(100, 0, 4, 40), "direita");
        assertEquals(2, PetRing.at(0, 100, 4, 40), "baixo");
        assertEquals(3, PetRing.at(-100, 0, 4, 40), "esquerda");
        assertEquals(0, PetRing.at(-5, -100, 9, 40), "um pouco à esquerda do alto ainda é o primeiro");
        assertEquals(-1, PetRing.at(10, 10, 4, 40), "meio");
        assertEquals(-1, PetRing.at(100, 0, 0, 40), "sem pets");
    }
}
