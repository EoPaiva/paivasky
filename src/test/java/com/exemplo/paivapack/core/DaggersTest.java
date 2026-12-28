package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class DaggersTest {
    private final Daggers d = new Daggers();

    @Test void theClickCountsBeforeTheServerAnswers() {
        assertEquals("ASHEN", d.mode("ASHEN", 0));
        d.clicked("ASHEN", 1000);
        assertEquals("AURIC", d.mode("ASHEN", 1100), "o item ainda não mudou, mas o jogador já clicou");
        assertEquals("AURIC", d.mode("AURIC", 1300));
        assertEquals("AURIC", d.mode("AURIC", 9000));
    }

    @Test void anUnansweredClickIsForgotten() {
        d.clicked("SPIRIT", 1000);
        assertEquals("CRYSTAL", d.mode("SPIRIT", 1500));
        assertEquals("SPIRIT", d.mode("SPIRIT", 1701));
    }

    @Test void twoClicksComeBackAndOneClickNeverCountsTwice() {
        d.clicked("ASHEN", 1000);
        d.clicked("ASHEN", 1020);
        assertEquals("AURIC", d.mode("ASHEN", 1030));
        d.clicked("ASHEN", 1200);
        assertEquals("ASHEN", d.mode("ASHEN", 1210));
    }

    @Test void theTitleWinsUntilTheItemChanges() {
        assertEquals("ASHEN", d.mode("ASHEN", 0));
        d.titled("AURIC");
        assertEquals("AURIC", d.mode("ASHEN", 10));
        assertEquals("AURIC", d.mode("AURIC", 20));
        assertEquals("ASHEN", d.mode("ASHEN", 30), "o item voltou sem título");
    }

    @Test void eachDaggerHasItsOwnMode() {
        d.clicked("ASHEN", 1000);
        assertEquals("SPIRIT", d.mode("SPIRIT", 1010));
        d.titled("CRYSTAL");
        assertEquals("AURIC", d.mode("ASHEN", 1020));
        assertEquals("CRYSTAL", d.mode("SPIRIT", 1020));
    }
}
