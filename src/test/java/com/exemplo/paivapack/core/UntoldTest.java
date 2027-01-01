package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class UntoldTest {
    private final Untold book = new Untold();

    @Test
    void theSameSentenceWithAnotherNumberIsKeptOnce() {
        assertTrue(book.add("Catch 50 Sea\nCreatures while in the rain.", 3));
        assertFalse(book.add("Catch 1,250 Sea Creatures while in the rain.", 3));
        assertEquals(List.of("Catch # Sea Creatures while in the rain."), book.take());
        assertEquals(List.of(), book.take());
        assertEquals(1, book.size());
    }

    @Test
    void namesAndWhatPlayersWroteStayOut() {
        assertFalse(book.add("Small Dolphin Charm", 1));
        assertFalse(book.add("Aspect of the Dragons", 3));
        assertFalse(book.add("Note: need healer that knows what to do", 3));
        assertFalse(book.add("[MVP+] uPaiiva: bora fazer essa run agora", 3));
        assertFalse(book.add("veja em https://exemplo.com o que eu fiz", 3));
        assertTrue(book.add("Upgrade your Dolphin Pet to EPIC", 1));
    }

    @Test
    void whatTheFileAlreadyHasIsNotWrittenAgain() {
        book.known(List.of("// comentário", "", "Catch # fish while in the rain."));
        assertEquals(1, book.size());
        assertFalse(book.add("Catch 7 fish while in the rain.", 3));
        assertEquals(List.of(), book.take());
        // Lido tarde: a frase já tinha aparecido, e não entra duas vezes
        Untold late = new Untold();
        late.add("Catch 7 fish while in the rain.", 3);
        late.known(List.of("Catch # fish while in the rain."));
        assertEquals(List.of(), late.take());
    }
}
