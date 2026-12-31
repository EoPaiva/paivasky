package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class EntryHoldTest {
    private final EntryHold hold = new EntryHold();

    @Test
    void whoAskedForABreakIsWaitedFor() {
        Set<String> here = Set.of("ana", "beto");
        hold.heard("Ana", "!dt banheiro", 1);
        assertEquals(List.of("Ana"), hold.waiting(List.of("Ana", "Beto"), here));
        hold.heard("Ana", "R", 1);
        assertTrue(hold.waiting(List.of("Ana", "Beto"), here).isEmpty());
    }

    @Test
    void whoIsNotHereYetIsWaitedFor() { assertEquals(List.of("Beto"), hold.waiting(List.of("Ana", "Beto"), Set.of("ana"))); }

    @Test
    void theWholePartyWithTicketsTellsOnce() {
        List<String> others = List.of("Ana", "Beto");
        hold.heard("Ana", "Ticket earned!", 5);
        assertFalse(hold.ready(5, others, true));
        hold.heard("beto", "peguei o ticket", 5);
        assertFalse(hold.ready(5, others, false));
        assertTrue(hold.ready(5, others, true));
        assertFalse(hold.ready(5, others, true));
        assertFalse(hold.ready(6, others, true), "outro concurso começa do zero");
    }

    @Test
    void talkingAboutTicketsIsNotHavingOne() {
        hold.heard("Ana", "alguém tem ticket sobrando?", 5);
        assertFalse(hold.ready(5, List.of("Ana"), true));
    }

    @Test
    void theTicketEndsTheBreakAndOldOnesDoNotCount() {
        hold.heard("Ana", "dt", 5);
        hold.heard("Ana", "ticket!", 5);
        assertTrue(hold.waiting(List.of("Ana"), Set.of("ana")).isEmpty());
        hold.heard("Beto", "ticket", 6);
        assertFalse(hold.ready(6, List.of("Ana", "Beto"), true), "o ticket da Ana era do concurso passado");
        hold.heard("Ana", "ticket", 6);
        assertTrue(hold.ready(6, List.of("Ana", "Beto"), true));
        hold.heard("Ana", "pausa", 6);
        hold.clear();
        assertTrue(hold.waiting(List.of("Ana"), Set.of("ana")).isEmpty());
    }
}
