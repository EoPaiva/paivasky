package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PaidBookTest {
    @Test void readsThePurchase() {
        assertEquals(new PaidBook.Bought("Heroic Hyperion ✪✪✪✪✪", 850_000_000), PaidBook.read("You purchased Heroic Hyperion ✪✪✪✪✪ for 850,000,000 coins!"));
        assertNull(PaidBook.read("Amigo: You purchased Hyperion for 1 coins!"));
        assertNull(PaidBook.read("You purchased a Cookie!"));
    }

    @Test void keepsAcrossRestartsAndForgetsTheOldest() {
        PaidBook book = new PaidBook();
        for (int i = 0; i < 2100; i++) book.put("id" + i, i, i);
        book.put("id150", 7, 9);
        PaidBook again = PaidBook.fromText(book.toText() + "estragada\nid\tx\ty\n");
        assertEquals(2000, again.size());
        assertNull(again.get("id50"));
        assertEquals(new PaidBook.Paid(7, 9), again.get("id150"));
        assertNull(again.get(""));
    }
}
