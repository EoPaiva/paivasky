package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class SeaRecordsTest {
    private static final SeaCreatures ALL = SeaCreatures.load();

    private static SeaRecords.Since caught(Notebook book, String message, int amount, long now) { return SeaRecords.caught(book, ALL.fromChat(message), amount, now); }


    private static String text(String name) { return ALL.message(name); }

    @Test void theTableKnowsWhatOthersKnow() {
        assertEquals("Titanoboa", ALL.fromChat("A massive Titanoboa surfaces. Its body stretches as far as the eye can see.").name());
        assertEquals("Titanoboa", ALL.fromChat("A massive Titanoboa surfaces. It's body stretches as far as the eye can see.").name());
        assertEquals("EPIC", ALL.fromChat(text("Manta Ray")).rarity());
        assertEquals("The Park", ALL.fromChat("Pitch darkness reveals a Night Squid.").place());
        assertEquals("MYTHIC", ALL.fromChat(text("Reindrake")).rarity());
        assertTrue(ALL.fromChat(text("Nutcracker")).rare(), "épica, mas todo mundo quer saber");
        assertTrue(ALL.fromChat(text("Carrot King")).rare());
        assertFalse(ALL.fromChat(text("Manta Ray")).rare());
    }

    @Test void sinceTheLastOne() {
        Notebook book = new Notebook();
        for (int i = 0; i < 10; i++) caught(book, text("Moogma"), 1, i);
        SeaRecords.Since first = caught(book, text("Thunder"), 1, 1000);
        assertEquals(new SeaRecords.Since(11, 0), first, "a primeira conta desde o começo, sem tempo");
        for (int i = 0; i < 4; i++) caught(book, text("Moogma"), 2, 2000);
        assertEquals(new SeaRecords.Since(9, 60_000), caught(book, text("Thunder"), 1, 61_000));
        SeaRecords.Rare r = SeaRecords.here(book, ALL, "Crimson Isle", 61_000).stream().filter(x -> x.name().equals("Thunder")).findFirst().orElseThrow();
        assertEquals(0, r.since());
        assertEquals(10, r.average());
        assertEquals(2, r.count());
    }

    @Test void waterDoesNotCountForLava() {
        Notebook book = new Notebook();
        caught(book, text("Thunder"), 1, 0);
        for (int i = 0; i < 50; i++) caught(book, text("Sea Walker"), 1, i);
        caught(book, text("Moogma"), 1, 60);
        assertEquals(1, SeaRecords.here(book, ALL, "Crimson Isle", 100).stream().filter(x -> x.name().equals("Thunder")).findFirst().orElseThrow().since());
    }

    @Test void eachIslandHasItsOwn() {
        Notebook book = new Notebook();
        List<String> hub = SeaRecords.here(book, ALL, "Hub", 0).stream().map(SeaRecords.Rare::name).toList();
        assertEquals(List.of("Water Hydra", "Hub Guardian"), hub, "a mais rara primeiro");
        assertTrue(SeaRecords.here(book, ALL, "The End", 0).isEmpty());
        assertEquals(List.of("Titanoboa", "Alligator"), SeaRecords.here(book, ALL, "Backwater Bayou", 0).stream().map(SeaRecords.Rare::name).toList());
    }

    @Test void theOnesFromNoIslandShowForAWhile() {
        Notebook book = new Notebook();
        caught(book, text("Great White Shark"), 1, 1000);
        assertEquals(List.of("Titanoboa", "Alligator", "Great White Shark"), SeaRecords.here(book, ALL, "Backwater Bayou", 2000).stream().map(SeaRecords.Rare::name).toList());
        assertEquals(2, SeaRecords.here(book, ALL, "Backwater Bayou", 1000 + 3 * 3_600_000L).size());
    }

    @Test void doubleHooks() {
        Notebook book = new Notebook();
        caught(book, text("Moogma"), 1, 0);
        caught(book, text("Moogma"), 1, 0);
        caught(book, text("Moogma"), 1, 0);
        caught(book, text("Thunder"), 2, 0);
        assertEquals(5, book.get("sea.total"));
        assertEquals(0.25, SeaRecords.doubles(book), 1e-9);
        assertEquals(2, book.get("sea.all.Thunder"));
        assertEquals(2, book.get("dry.Flash I"), "duas criaturas são duas chances");
    }

    @Test void theRealDoubleHookMessage() {
        for (String line : new String[] {"It's a Double Hook!", "It's a Double Hook! Woot woot!", "Double Hook!"}) {
            FishingLog log = new FishingLog();
            log.message(line, 0, ALL);
            log.message(text("Moogma"), 1, ALL);
            assertEquals(2, log.total(), line);
            log.message(text("Moogma"), 2, ALL);
            assertEquals(3, log.total(), "só vale para a próxima");
            assertEquals(0.5, log.doubles(), 1e-9);
        }
        for (String line : new String[] {"It's a Double Hook!", "It's a Double Hook! Woot woot!", "Double Hook!"}) assertTrue(FishingLog.isDouble(line), line);
        for (String line : new String[] {"Party > Ana: It's a Double Hook!", "Double Hook Chance: +5", ""}) assertFalse(FishingLog.isDouble(line), line);
        FishingLog log = new FishingLog();
        log.message("Party > Ana: It's a Double Hook!", 0, ALL);
        log.message(text("Moogma"), 1, ALL);
        assertEquals(1, log.total());
    }

    @Test void theAnswerForTheParty() {
        Notebook book = new Notebook();
        for (int i = 0; i < 212; i++) caught(book, text("Moogma"), 1, 0);
        assertEquals("Thunder 212, Lord Jawbus 212, Ragnarok 212", SeaRecords.tell(book, ALL, "Crimson Isle", "", 0, 3));
        assertEquals("Thunder 212", SeaRecords.tell(book, ALL, "Hub", "thunder", 0, 3));
        assertEquals("Lord Jawbus 212", SeaRecords.tell(book, ALL, "Hub", "jawbus", 0, 3));
        assertNull(SeaRecords.tell(book, ALL, "The End", "", 0, 3));
        assertNull(SeaRecords.tell(book, ALL, "The End", "nada", 0, 3));
    }
}
