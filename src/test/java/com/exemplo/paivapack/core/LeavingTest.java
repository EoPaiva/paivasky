package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class LeavingTest {
    private static final long NOW = 1_700_000_000_000L;

    private static List<String> texts(Notebook book, List<String> ready, List<Daily.Task> daily) { return Leaving.list(book, ready, daily, true, true).stream().map(Leaving.Loose::text).toList(); }

    @Test
    void nothingLooseSaysNothing() { assertEquals(List.of(), texts(new Notebook(), List.of(), List.of())); }

    @Test
    void theForgeCountStaysAfterLeavingTheMines() {
        Notebook book = new Notebook();
        Leaving.forge(book, 2);
        Leaving.forge(book, -1); // fora das minas o Tab não diz nada
        assertEquals(List.of("2 forjas vazias"), texts(book, List.of(), List.of()));
        assertEquals(List.of(), Leaving.list(book, List.of(), List.of(), false, true));
        Leaving.forge(book, 0);
        assertEquals(List.of(), texts(book, List.of(), List.of()));
    }

    @Test
    void katIsFreeOnlyAfterGivingAPetBack() {
        Notebook book = new Notebook();
        PetSitter kat = new PetSitter();
        kat.hear(book, "[NPC] Kat: I'll get your Legendary Bat upgraded to Mythic in no time!", NOW);
        kat.hear(book, "[NPC] Kat: Come back in 1 day, 3 hours to pick it up!", NOW);
        assertEquals(List.of(), texts(book, List.of(), List.of()));
        kat.hear(book, "[NPC] Kat: I was able to upgrade your pet perfectly!", NOW);
        assertEquals(List.of("Kat sem nenhum pet"), texts(book, List.of(), List.of()));
        assertEquals(List.of(), PetSitter.all(book), "a vaga não é um pet");
        kat.hear(book, "[NPC] Kat: Come back in 2 hours to pick it up!", NOW);
        assertEquals(List.of(), texts(book, List.of(), List.of()));
    }

    @Test
    void longListsAreCut() {
        List<Daily.Task> daily = Daily.tasks(new Notebook(), List.of(), NOW);
        List<String> all = texts(new Notebook(), List.of("Drill Motor"), daily);
        assertEquals("Pronto para pegar: Drill Motor", all.getFirst());
        assertEquals("Falta hoje (" + daily.size() + "): " + daily.get(0).name() + ", " + daily.get(1).name() + "...", all.getLast());
    }
}
