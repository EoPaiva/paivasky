package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ClickRateTest {
    @Test void onlyTheLastSecondCounts() {
        ClickRate r = new ClickRate();
        assertEquals(0, r.count(5000));
        for (int i = 0; i < 10; i++) r.click(5000 + i * 100);
        assertEquals(10, r.count(5950));
        assertEquals(9, r.count(6000));
        assertEquals(0, r.count(7000));
    }
}
