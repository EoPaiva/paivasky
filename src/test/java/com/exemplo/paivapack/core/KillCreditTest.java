package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class KillCreditTest {
    private final KillCredit credit = new KillCredit();

    @Test
    void aHitByHandCountsWithoutTheBar() {
        credit.touched(1, 0);
        credit.died(1, 3, 500);
        assertEquals(1, credit.take(500));
        assertEquals(0, credit.take(5000));
    }

    @Test
    void aBowKillCountsByTheXp() {
        credit.died(1, 35, 1000);
        credit.bar("4,000/4,000❤     +40 Combat (1,040/50,000)     900/900✎", 1200);
        assertEquals(0, credit.take(1300));
        assertEquals(1, credit.take(2000));
        assertEquals(0, credit.take(9000));
    }

    @Test
    void theXpMayComeBeforeTheDeath() {
        credit.bar("+40 Combat (12.5%)", 1000);
        credit.died(1, 8, 1400);
        assertEquals(1, credit.take(1800));
    }

    @Test
    void theNeighbourDoesNotCount() {
        credit.died(1, 6, 1000);
        credit.died(2, 9, 1200);
        assertEquals(0, credit.take(9000));
    }

    @Test
    void oneXpForTwoDeathsIsOneKill() {
        credit.died(1, 5, 1000);
        credit.bar("+40 Combat (1,040/50,000)", 1000);
        assertEquals(1, credit.take(3000));
        credit.died(2, 5, 10_000);
        credit.died(3, 20, 10_000);
        credit.bar("+40 Combat (1,080/50,000)", 10_100);
        assertEquals(1, credit.take(12_000));
    }

    @Test
    void anAbilityThatKillsThreeCountsThree() {
        credit.died(1, 5, 1000);
        credit.bar("+40 Combat (1,040/50,000)", 1000);
        assertEquals(1, credit.take(3000));
        for (int i = 2; i < 5; i++) credit.died(i, i, 10_000);
        credit.bar("+40 Combat (1,160/50,000)", 10_100); // a barra só mostrou o último, o total subiu três vezes
        assertEquals(3, credit.take(12_000));
    }

    @Test
    void theHandKillPaysItsOwnXp() {
        credit.died(1, 5, 1000);
        credit.bar("+40 Combat (1,040/50,000)", 1000);
        credit.take(3000);
        credit.touched(2, 9000);
        credit.died(2, 3, 10_000);
        credit.died(3, 2, 10_000);
        credit.bar("+40 Combat (1,080/50,000)", 10_100);
        assertEquals(1, credit.take(12_000));
    }

    @Test
    void theSameTextStillOnTheBarIsNotANewKill() {
        credit.bar("+40 Combat (1,040/50,000)", 1000);
        credit.take(3000);
        credit.died(1, 5, 5000);
        credit.bar("+40 Combat (1,040/50,000)", 5000);
        assertEquals(0, credit.take(9000));
    }

    @Test
    void withTheBarOffTheClickDecides() {
        for (int i = 0; i < 2; i++) {
            credit.touched(i, 0);
            credit.died(i, 3, 100);
        }
        credit.take(5000);
        credit.used(6000);
        credit.died(7, 10, 6500);
        credit.died(8, 40, 6500);
        assertEquals(1, credit.take(12_000));
    }
}
