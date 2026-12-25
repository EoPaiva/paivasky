package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PetSitterTest {
    private static final long HOUR = 3_600_000L;
    private final Notebook book = new Notebook();
    private final PetSitter kat = new PetSitter();

    private boolean say(String text, long now) { return kat.hear(book, "[NPC] Kat: " + text, now); }

    @Test void remembersThePetAndWhenItIsReady() {
        say("I'll get your Wolf upgraded to Epic in no time!", 1000);
        assertTrue(say("Come back in 1 day, 3 hours to pick it up!", 1000));
        assertEquals(List.of(Map.entry("Wolf Epic", 1000 + 27 * HOUR)), PetSitter.all(book));
        say("I'm currently taking care of your Wolf!", 2000); // ela não repete a raridade
        say("You can pick it up in 26 hours.", 2000);
        assertEquals(List.of(Map.entry("Wolf Epic", 2000 + 26 * HOUR)), PetSitter.all(book));
        assertTrue(PetSitter.done(book, 3000).isEmpty());
        assertEquals(List.of("Wolf Epic"), PetSitter.done(book, 30 * HOUR));
        assertTrue(PetSitter.done(book, 30 * HOUR).isEmpty(), "avisa uma vez só");
        assertEquals(1, PetSitter.all(book).size()); // continua na lista até o jogador pegar
        say("I was able to upgrade your pet Wolf to Epic.", 31 * HOUR);
        assertTrue(PetSitter.all(book).isEmpty());
    }

    @Test void flowersSkipTime() {
        say("I'm currently taking care of your Phoenix!", 0);
        say("You can pick it up in 6 days.", 0);
        say("A bouquet? For me? How sweet!", 0);
        assertEquals(24 * HOUR, PetSitter.all(book).getFirst().getValue());
        say("A flower? For me? How sweet!", HOUR);
        assertEquals(HOUR, PetSitter.all(book).getFirst().getValue()); // nunca antes de agora
        assertEquals(List.of("Phoenix"), PetSitter.done(book, HOUR));
    }

    @Test void onlyKatSpeaksForKat() {
        assertFalse(kat.hear(book, "Party > Ana: [NPC] Kat: You can pick it up in 6 days.", 0));
        assertFalse(say("You can pick it up in a while.", 0));
        assertTrue(PetSitter.all(book).isEmpty());
        assertEquals(27 * HOUR + 60_000, PetSitter.millis("1d 3h 1m"));
    }
}
