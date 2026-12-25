package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.SecretHunt.Place;
import java.util.List;
import org.junit.jupiter.api.Test;

class SecretHuntTest {
    private static String pick(int need, Place... all) { return SecretHunt.text(SecretHunt.pick(List.of(all), need)); }

    @Test
    void theNearRoomComesFirst() { assertEquals("Perto 3", pick(3, new Place("Longe", 3, 6), new Place("Perto", 3, 1))); }

    @Test
    void aFullRoomPaysTheWalk() { assertEquals("Cheia 6", pick(4, new Place("Pouca", 1, 2), new Place("Cheia", 6, 3))); }

    @Test
    void onlyUntilItIsEnough() {
        assertEquals("A 2, B 2", pick(3, new Place("A", 2, 0), new Place("B", 2, 1), new Place("C", 2, 2)));
        assertEquals("", pick(0, new Place("A", 2, 0)));
    }

    @Test
    void neverMoreThanThreeNorWhatCannotBeReached() {
        assertEquals("A 1, B 1, C 1", pick(9, new Place("A", 1, 0), new Place("B", 1, 1), new Place("C", 1, 2), new Place("D", 1, 3)));
        assertEquals("", pick(2, new Place("Presa", 4, -1), new Place("Vazia", 0, 1)));
    }
}
