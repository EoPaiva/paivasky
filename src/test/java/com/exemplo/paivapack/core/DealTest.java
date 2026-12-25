package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class DealTest {
    @Test void readsOnlyBuyItNow() {
        assertEquals(1_250_000, Deal.price(List.of("Seller: x", "Buy it now: 1,250,000 coins", "Ends in: 5h")));
        assertEquals(0, Deal.price(List.of("Starting bid: 1,250,000 coins")));
    }

    @Test void oneAbsurdAuctionDoesNotMakeTheRestCheap() {
        assertEquals(10, Deal.worth(500, 10, 0));
        assertEquals(8, Deal.worth(8, 10, 0));
        assertEquals(8, Deal.worth(8, 0, 0));
        assertEquals(0, Deal.worth(0, 10, 50));
    }

    @Test void whatWasPutInCountsForLess() { assertEquals(100 + 40 * 0.75, Deal.worth(100, 0, 140)); }

    @Test void saysNothingAboutTheUsualPrice() {
        assertEquals("", Deal.text(95, 100));
        assertEquals("", Deal.text(120, 100));
        assertEquals("-32%", Deal.text(68, 100));
        assertEquals("+40%", Deal.text(140, 100));
        assertEquals("5x", Deal.text(500, 100));
        assertEquals("99x", Deal.text(1e9, 1));
        assertEquals("", Deal.text(0, 100));
        assertTrue(Deal.great(75, 100));
        assertFalse(Deal.great(80, 100));
    }

    @Test void breakEvenGivesBackWhatWasPaid() {
        for (double paid : new double[] {100, 999_000, 9_950_000, 50_000_000, 99_000_000, 450_000_000}) {
            double ask = BinPrice.even(paid, false);
            assertTrue(BinPrice.left(BinPrice.even(paid, true), true) >= paid - 1, "com o Derpy, pagou " + paid);
            assertTrue(BinPrice.left(ask, false) >= paid - 1, "pagou " + paid + ", pedir " + ask);
            assertTrue(ask < paid * 1.05, "pagou " + paid + ", pedir " + ask);
        }
    }
}
