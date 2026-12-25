package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class FloorMoneyTest {
    @Test
    void readsTheFloorFromCroesus() {
        assertEquals("F5", FloorMoney.floor("The Catacombs", List.of("Floor V", "", "No chests opened yet!")));
        assertEquals("M7", FloorMoney.floor("Master Mode The Catacombs", List.of(" Floor VII ")));
        assertNull(FloorMoney.floor("Kuudra's Hollow", List.of("Infernal Tier")));
        assertTrue(FloorMoney.unopened(List.of("Floor V", " No chests opened yet!")));
        assertFalse(FloorMoney.unopened(List.of("Opened Chest: Wood")));
    }

    @Test
    void severalChestsOfOneRunCountOnce() {
        Notebook book = new Notebook();
        FloorMoney.add(book, "M7", 1_000_000, true);
        FloorMoney.add(book, "M7", 500_000, false);
        FloorMoney.add(book, "M7", -100_000, true);
        FloorMoney.add(book, "F7", 10, true);
        assertEquals(2, FloorMoney.runs(book, "M7"));
        assertEquals(700_000, FloorMoney.each(book, "M7"));
        assertEquals(0, FloorMoney.each(book, "F1"));
    }
}
