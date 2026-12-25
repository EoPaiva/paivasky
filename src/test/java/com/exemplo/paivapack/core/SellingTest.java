package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class SellingTest {
    @Test void aSellOfferCountsWhatIsLeft() {
        Selling.Sale s = Selling.order("SELL Enchanted Diamond", List.of("Worth 1.5M coins", "", "Offer amount: 1,000x", "Filled: 500/1,000 (50%)", "", "Price per unit: 1,500 coins", "", "You have 740,625 coins to claim!"));
        assertEquals("Enchanted Diamond", s.name());
        assertEquals(750_000, s.open(), 0.01);
        assertEquals(740_625, s.ready());
        assertEquals(750_000 * 0.9875 + 740_625, s.net(), 0.01);
        assertFalse(s.buying());
    }

    @Test void nothingTradedYetHasNoFilledLine() { assertEquals(2_082.3 * 50, Selling.order("SELL Coal", List.of("Offer amount: 50x", "Price per unit: 2,082.3 coins")).open(), 0.01); }

    @Test void aFullOfferIsOnlyReady() {
        Selling.Sale s = Selling.order("SELL Coal", List.of("Offer amount: 59x", "Filled: 59/59 100%!", "Price per unit: 100 coins", "You have 5,826 coins to claim!"));
        assertEquals(0, s.open());
        assertEquals(5_826, s.ready());
    }

    @Test void aBuyOrderIsMoneyParked() {
        Selling.Sale s = Selling.order("BUY Magma Slug Shard", List.of("Order amount: 4x", "Filled: 1/4 (25%)", "Price per unit: 1,000 coins", "You have 1 items to claim!"));
        assertTrue(s.buying());
        assertEquals(3_000, s.open());
        assertEquals(0, s.net());
        assertNull(Selling.order("Go Back", List.of()));
    }

    @Test void auctions() {
        assertEquals(990e6, Selling.auction("Hyperion", List.of("Buy it now: 990,000,000 coins", "Status: Active")).open());
        assertEquals(990e6 * 0.99, Selling.auction("Hyperion", List.of("Buy it now: 990,000,000 coins")).net(), 1);
        assertEquals(5e6, Selling.auction("Bee", List.of("Sold for: 5,000,000 coins", "Status: Sold!")).ready());
        assertEquals(700, Selling.auction("Bee", List.of("Starting bid: 100 coins", "Top bid: 700 coins")).open());
        assertEquals(100, Selling.auction("Bee", List.of("Starting bid: 100 coins")).open());
        assertEquals(0, Selling.auction("Bee", List.of("Buy it now: 5 coins", "Status: Expired!")).open());
        assertNull(Selling.auction("Create Auction", List.of("Set up a new one")));
    }
}
