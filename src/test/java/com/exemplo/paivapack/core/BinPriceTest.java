package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BinPriceTest {
    @Test
    void theListingFeeFollowsThePrice() {
        assertEquals(50_000, BinPrice.listing(5_000_000), 0.01);
        assertEquals(1_000_000, BinPrice.listing(50_000_000), 0.01);
        assertEquals(5_000_000, BinPrice.listing(200_000_000), 0.01);
    }

    @Test
    void claimingIsFreeUpToAMillion() {
        assertEquals(0, BinPrice.claiming(1_000_000, false));
        assertEquals(5_000, BinPrice.claiming(1_005_000, false), 0.01);
        assertEquals(20_000, BinPrice.claiming(2_000_000, false), 0.01);
        assertEquals(80_000, BinPrice.claiming(2_000_000, true), 0.01);
    }

    @Test
    void askingALittleLessCanPayMore() {
        assertEquals(9_999_999, BinPrice.better(10_050_000, false));
        assertEquals(0, BinPrice.better(10_500_000, false));
        assertEquals(100_000_000, BinPrice.better(100_300_000, false));
        assertEquals(0, BinPrice.better(103_000_000, false));
        assertEquals(0, BinPrice.better(3_000_000, false));
    }

    @Test
    void whatIsLeft() {
        assertEquals(48_500_000, BinPrice.left(50_000_000, false), 0.01);
        assertEquals(899, BinPrice.under(900.4));
        assertEquals(1, BinPrice.under(1));
    }
}
