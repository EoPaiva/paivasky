package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GoalTest {
    private final Notebook book = new Notebook();

    private void day(long day, long in, long out) {
        if (in > 0) book.add("extrato." + day + ".PLAY.in", in);
        if (out > 0) book.add("extrato." + day + ".AUCTION.out", out);
    }

    @Test
    void thePaceCountsQuietDaysAndNotTheDayOfABigBuy() {
        day(100, 10_000_000, 0);
        day(102, 20_000_000, 0);
        day(103, 5_000_000, 400_000_000);
        assertEquals(30_000_000 / 4.0, Goal.pace(book, 103), 1);
    }

    @Test
    void onlyTheLastWeekCounts() {
        day(50, 900_000_000, 0);
        day(100, 7_000_000, 0);
        assertEquals(1_000_000, Goal.pace(book, 106), 1);
        assertEquals(0, Goal.pace(book, 120));
    }

    @Test
    void forecast() {
        assertEquals(4, Goal.days(100, 30));
        assertEquals(0, Goal.days(0, 30));
        assertEquals(-1, Goal.days(100, 0), "sem ritmo não há previsão");
        assertEquals(-1, Goal.days(1e12, 1), "décadas não ajudam ninguém");
    }

    @Test
    void readsTheBank() {
        assertEquals(50_000_000, Goal.bank("You have deposited 1,000,000 coins! You now have 50M coins in your account!"));
        assertEquals(1_234_567, Goal.bank("You have withdrawn 10k coins! You now have 1,234,567 coins in your account!"));
        assertEquals(-1, Goal.bank("You have deposited nothing"));
    }

    @Test
    void aGoalFromAFileIsChecked() {
        assertTrue(new Goal("HYPERION", 1).fix());
        assertTrue(new Goal("", 5e8).fix());
        assertFalse(new Goal("", 0).fix(), "sem item e sem quantia não é meta");
        Goal many = new Goal("HYPERION", 1);
        many.amount = 900;
        assertTrue(many.fix());
        assertEquals(CraftGoal.MOST, many.amount);
    }

    @Test
    void howMuchAPurchaseDelaysIt() {
        assertEquals(5, Goal.delay(100, 40, 50, 10), "faltavam 6 dias, passam a faltar 11");
        assertEquals(0, Goal.delay(100, 200, 50, 10), "sobra dinheiro para os dois");
        assertEquals(3, Goal.delay(100, 120, 50, 10), "só a parte que passa a faltar");
        assertEquals(0, Goal.delay(100, 40, 50, 0), "sem ritmo não há conta");
        assertEquals(0, Goal.delay(0, 40, 50, 10), "meta sem preço");
        assertEquals(1, Goal.delay(100, 40, 1, 10), "um pouco também atrasa");
    }

    @Test
    void theReserve() {
        assertEquals(50e6, Goal.reserve("50m"));
        assertEquals(1_500_000, Goal.reserve("1,500,000"));
        assertEquals(0, Goal.reserve("0"));
        assertEquals(-1, Goal.reserve("muito"));
        assertEquals(-1, Goal.reserve("-5m"));
        assertTrue(Goal.breaks(60e6, 11e6, 50e6));
        assertFalse(Goal.breaks(60e6, 10e6, 50e6), "ficar exatamente na reserva pode");
        assertFalse(Goal.breaks(60e6, 11e6, 0), "sem reserva");
        assertFalse(Goal.breaks(0, 11e6, 50e6), "a bolsa ainda não foi lida");
    }
}
