package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class CarryBookTest {
    private final List<Carry> all = new ArrayList<>(List.of(new Carry("Bia", 2, 1_200_000)));
    private final CarryBook book = new CarryBook();

    @Test
    void readsTheCommand() {
        Carry c = CarryBook.read("Bia 5 1.2m");
        assertEquals("Bia", c.name);
        assertEquals(5, c.asked);
        assertEquals(1_200_000, c.price, 0.01);
        assertEquals(1, CarryBook.read("Bia").asked);
        assertNull(CarryBook.read("Bia muitas"));
        assertNull(CarryBook.read("Bia 0"));
    }

    @Test
    void askingAgainAdds() {
        CarryBook.add(all, new Carry("bia", 3, 0));
        assertEquals(1, all.size());
        assertEquals(5, all.getFirst().asked);
        assertEquals(1_200_000, all.getFirst().price);
    }

    @Test
    void countsOnceEachTimeAndStops() {
        assertNotNull(book.did(all, "Bia", 0));
        assertNull(book.did(all, "Bia", 1000), "a segunda parte do mesmo boss");
        assertNull(book.did(all, "Leo", 9000));
        assertTrue(book.did(all, "Bia", 9000).finished());
        assertNull(book.did(all, "Bia", 30_000), "já fez todas");
    }

    @Test
    void theTradePays() {
        assertNull(book.chat(all, "Trade completed with [MVP+] Bia!"));
        assertNull(book.chat(all, " - 1x Enchanted Diamond"));
        assertEquals("Bia", book.chat(all, " + 500k coins").name);
        assertEquals(500_000, all.getFirst().paid);
        assertEquals(1_900_000, all.getFirst().owes());
    }

    @Test
    void coinsAfterAnotherMessageAreNotHers() {
        book.chat(all, "Trade completed with Bia!");
        book.chat(all, "You found a chest!");
        assertNull(book.chat(all, " + 500k coins"));
        assertEquals(0, all.getFirst().paid);
    }

    @Test
    void aBrokenFileIsRepaired() {
        Carry c = new Carry("Bia", 9999, Double.NaN);
        assertTrue(c.fix());
        assertEquals(Carry.MOST, c.asked);
        assertEquals(0, c.price);
        assertFalse(new Carry("nome com espaço", 1, 0).fix());
    }

    @Test void onlyAPendingCustomerCountsAsYours() {
        List<Carry> all = new ArrayList<>();
        assertFalse(CarryBook.waits(all, "Bia"));
        CarryBook.add(all, new Carry("Bia", 1, 0));
        assertTrue(CarryBook.waits(all, "bia"));
        assertFalse(CarryBook.waits(all, "Leo"));
        new CarryBook().did(all, "Bia", 0);
        assertFalse(CarryBook.waits(all, "Bia"), "o carry dela já acabou");
    }
}
