package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SteadyPurseTest {
    private final SteadyPurse purse = new SteadyPurse();

    @Test
    void aZeroThatLastsIsAnEmptyPurse() {
        assertEquals(5_000_000, purse.see(5_000_000, 0));
        assertEquals(-1, purse.see(0, 1000), "pode ser só o placar chegando");
        assertEquals(-1, purse.see(0, 5999));
        assertEquals(0, purse.see(0, 6000));
        assertEquals(20, purse.see(20, 6500), "o que entra vale na hora");
        assertEquals(-1, purse.see(0, 7000), "e o próximo zero espera de novo");
    }

    @Test
    void aMissingLineIsNotAZero() {
        purse.see(5_000_000, 0);
        assertEquals(-1, purse.see(-1, 1000));
        assertEquals(-1, purse.see(-1, 60_000));
        assertEquals(-1, purse.see(0, 61_000), "o tempo sem a linha não conta");
    }

    @Test
    void anotherWorldStartsAgain() {
        purse.see(0, 0);
        purse.leave();
        assertEquals(-1, purse.see(0, 6000));
        assertEquals(0, purse.see(0, 11_000));
    }
}
