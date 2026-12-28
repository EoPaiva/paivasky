package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class PossessionTest {
    private static final List<Integer> ALL = List.of(1, 2, 3, 4);

    private static Integer run(Possession p, int id, int ticks, List<Integer> able) {
        Integer last = null;
        for (int i = 0; i < ticks; i++) {
            p.tick();
            p.clue(id, 1.5);
            last = p.pick(able);
        }
        return last;
    }

    @Test void theWolfUnderTheNameTag() {
        Possession p = new Possession();
        assertNull(run(p, 2, 3, ALL), "três ticks ainda não são certeza");
        assertEquals(2, run(p, 2, 20, ALL));
    }

    @Test void oneCrossingUnderTheTagDoesNotStealIt() {
        Possession p = new Possession();
        run(p, 2, 40, ALL);
        assertEquals(2, run(p, 3, 4, ALL));
        assertEquals(3, run(p, 3, 40, ALL), "mas quem fica embaixo dela passa a valer");
    }

    @Test void whatOnlyThePossessedDoesIsEnough() {
        Possession p = new Possession();
        p.acted(4);
        assertEquals(4, p.pick(ALL));
    }

    @Test void ruledOutAndStunnedNeverCount() {
        Possession p = new Possession();
        p.not(1);
        assertNull(run(p, 1, 40, ALL));
        assertEquals(2, run(p, 2, 40, ALL));
        assertNull(p.pick(List.of(1, 3, 4)), "o que caiu deixa de ser o alvo");
    }
}
