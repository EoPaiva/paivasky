package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PurseFloorTest {
    private final PurseFloor floor = new PurseFloor();

    @Test
    void tellsOnceWhenItIsCrossed() {
        assertFalse(floor.purse(60, 50, 0));
        assertFalse(floor.purse(40, 50, 1000), "o banco pode falar depois do placar");
        assertTrue(floor.purse(40, 50, 4000));
        assertFalse(floor.purse(39, 50, 8000));
        assertFalse(floor.purse(60, 50, 9000));
        floor.purse(30, 50, 10_000);
        assertTrue(floor.purse(30, 50, 13_000), "passou de novo");
    }

    @Test
    void aDepositIsNotSpending() {
        floor.purse(60, 50, 0);
        floor.purse(5, 50, 1000);
        floor.bank(1500);
        assertFalse(floor.purse(5, 50, 4000));
        floor.purse(60, 50, 60_000);
        floor.bank(61_000);
        floor.purse(5, 50, 61_500);
        assertFalse(floor.purse(5, 50, 65_000), "a mensagem veio antes do placar");
    }

    @Test
    void whoWasAlreadyWarnedIsNotToldTwice() {
        floor.purse(60, 50, 0);
        floor.warned(1000);
        floor.purse(40, 50, 5000);
        assertFalse(floor.purse(40, 50, 8000));
    }

    @Test
    void startingBelowOrWithoutAReserveIsSilent() {
        floor.purse(40, 50, 0);
        assertFalse(floor.purse(39, 50, 5000));
        floor.purse(60, 0, 6000);
        floor.purse(1, 0, 7000);
        assertFalse(floor.purse(1, 0, 11_000));
        floor.purse(60, 50, 12_000);
        floor.leave();
        floor.purse(10, 50, 13_000);
        assertFalse(floor.purse(10, 50, 17_000), "outro perfil não é um gasto");
    }

    @Test
    void comingBackUpInTimeIsNotACrossing() {
        floor.purse(60, 50, 0);
        floor.purse(40, 50, 1000);
        floor.purse(70, 50, 2000);
        assertFalse(floor.purse(70, 50, 5000));
    }
}
