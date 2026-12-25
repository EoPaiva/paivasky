package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.exemplo.paivapack.core.FreezeClock.State;
import com.exemplo.paivapack.core.FreezeClock.Step;
import org.junit.jupiter.api.Test;

class FreezeClockTest {
    private static final String LINE = "[BOSS] The Professor: Oh? You found my Guardians' one weakness?";
    private final FreezeClock clock = new FreezeClock();

    @Test
    void theProfessorIsFrozenAsSoonAsHeComesOut() {
        assertNull(clock.at(0, 60));
        clock.hear("Ana: " + LINE, 5);
        assertNull(clock.at(5, 60), "alguém só escreveu isso");
        clock.hear(LINE, 10);
        assertEquals(new State(Step.WAIT, 60, 60), clock.at(10, 60));
        assertEquals("1.0s", clock.at(50, 60).seconds());
        assertEquals(new State(Step.USE, 100, 100), clock.at(70, 60));
        clock.used(75);
        assertEquals(new State(Step.CHARGE, 100, 100), clock.at(75, 60));
        clock.used(120); // o texto continua na barra
        assertEquals(new State(Step.FROZEN, 200, 200), clock.at(175, 60));
        assertNull(clock.at(375, 60));
    }

    @Test
    void theSoundOfTheIceIsWorthMoreThanTheMath() {
        clock.used(0);
        clock.rang(20);
        assertEquals(Step.CHARGE, clock.at(20, 60).step(), "esse era o de outra pessoa");
        clock.rang(94);
        assertEquals(new State(Step.FROZEN, 200, 200), clock.at(94, 60));
    }

    @Test
    void withoutUsingItTheCallEndsWhenItIsTooLate() {
        clock.hear(LINE, 0);
        assertEquals(Step.USE, clock.at(159, 60).step());
        assertNull(clock.at(160, 60));
    }

    @Test
    void anOldCircleDoesNotHideTheCall() {
        clock.used(0);
        clock.hear(LINE, 40);
        assertEquals(Step.WAIT, clock.at(60, 60).step());
    }
}
