package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class FirstHitTest {
    @Test void theBeamEndsAtTheFirstHit() {
        FirstHit h = new FirstHit();
        assertTrue(h.waits("Ana", 7, 0));
        assertTrue(h.waits("Bia", 8, 0));
        h.hit(7, 100);
        assertFalse(h.waits("Ana", 7, 200));
        assertTrue(h.waits("Bia", 8, 200), "bater em um não apaga o do outro");
    }

    /** Um miniboss só passa a ser do jogador quando ele bate: o feixe não pode acender depois do golpe. */
    @Test void aHitBeforeItWasKnownStillCounts() {
        FirstHit h = new FirstHit();
        h.hit(7, 0);
        assertFalse(h.waits("#7", 7, 50));
        for (int i = 100; i < 400; i++) h.hit(i, 60);
        assertTrue(h.waits("#8", 8, 70));
    }

    /** Alguns bosses trocam de corpo no meio da luta: a segunda vida não é um boss novo. */
    @Test void aSecondBodyIsTheSameFight() {
        FirstHit h = new FirstHit();
        h.waits("Ana", 7, 0);
        h.hit(7, 100);
        assertFalse(h.waits("Ana", 9, 3000));
        assertFalse(h.waits("Ana", 9, 11000), "enquanto ele está à vista, a luta continua");
        assertTrue(h.waits("Ana", 12, 11000 + FirstHit.GONE + 1), "outro boss, bem depois");
    }

    @Test void theNextBossStartsFresh() {
        FirstHit h = new FirstHit();
        h.waits("Ana", 7, 0);
        h.hit(7, 100);
        h.over("Ana");
        assertTrue(h.waits("Ana", 8, 200));
        h.hit(99, 300);
        assertTrue(h.waits("Ana", 8, 400), "bater em um mob qualquer não conta");
        h.hit(8, 500);
        h.clear();
        assertTrue(h.waits("Ana", 8, 600));
    }
}
