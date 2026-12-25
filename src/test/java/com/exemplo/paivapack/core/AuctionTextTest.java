package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class AuctionTextTest {
    @Test
    void readsBothMessages() {
        assertEquals(new AuctionText.News(false, "MrBaiacu", 59_083, "Firedust Dagger"), AuctionText.read("[Auction] MrBaiacu outbid you by 59,083 coins for Firedust Dagger CLICK"));
        assertEquals(new AuctionText.News(true, "EuropaPlus", 2_650_000, "Atmospheric Filter"), AuctionText.read("[Auction] EuropaPlus bought Atmospheric Filter for 2,650,000 coins CLICK"));
    }

    @Test
    void aPlayerCannotFakeIt() {
        assertNull(AuctionText.read("[MVP+] Bia: [Auction] Bia outbid you by 1 coin for Dirt CLICK"));
        assertNull(AuctionText.read("Party > Bia: [Auction] Bia bought Dirt for 1 coin CLICK"));
    }
}
