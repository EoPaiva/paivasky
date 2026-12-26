package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class IdleTest {
    private final Notebook book = new Notebook();

    private static List<String> ids(List<Idle.Item> all) { return all.stream().map(Idle.Item::id).toList(); }

    @Test
    void countsFromTheFirstTimeItWasSeenStored() {
        Idle.stored(book, List.of("HYPERION"), 100);
        Idle.stored(book, List.of("HYPERION"), 107);
        assertEquals(List.of(new Idle.Item("HYPERION", 1, 5e8, 10)), Idle.list(book, Map.of("HYPERION", 1L), id -> 5e8, 110, 7));
    }

    @Test
    void usingItStartsTheCountAgain() {
        Idle.stored(book, List.of("HYPERION"), 100);
        Idle.used(book, "HYPERION", 105);
        Idle.stored(book, List.of("HYPERION"), 106);
        assertEquals(List.of(), Idle.list(book, Map.of("HYPERION", 1L), id -> 5e8, 111, 7));
        assertEquals(7, Idle.list(book, Map.of("HYPERION", 1L), id -> 5e8, 112, 7).getFirst().days());
    }

    @Test
    void aNeverSeenItemIsNotCalledIdle() {
        assertEquals(List.of(), Idle.list(book, Map.of("HYPERION", 1L), id -> 5e8, 500, 7));
    }

    @Test
    void onlyWhatIsWorthSellingAndTheMostValuableFirst() {
        Idle.stored(book, List.of("A", "B", "C", "D"), 100);
        Map<String, Long> have = Map.of("A", 1L, "B", 64L, "C", 1L, "D", 1L);
        Map<String, Double> price = Map.of("A", 2e6, "B", 1e5, "C", 999_999.0, "D", 0.0);
        List<Idle.Item> all = Idle.list(book, have, price::get, 130, 7);
        assertEquals(List.of("B", "A"), ids(all));
        assertEquals(6.4e6, all.getFirst().coins());
        assertEquals(8.4e6, Idle.total(all));
    }

    @Test
    void forgetsWhatIsLongGone() {
        Idle.stored(book, List.of("OLD", "KEPT"), 100);
        Idle.stored(book, List.of("KEPT"), 100 + Idle.FORGET);
        assertTrue(book.has("usado.OLD"));
        Idle.stored(book, List.of("KEPT"), 101 + Idle.FORGET);
        assertFalse(book.has("usado.OLD"));
        assertEquals(100, book.get("usado.KEPT"));
    }
}
