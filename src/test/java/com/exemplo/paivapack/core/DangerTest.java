package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DangerTest {
    private final Notebook book = new Notebook();

    @BeforeEach
    void portuguese() { Words.use("pt", ""); }

    @Test
    void oneDeathIsNotAPattern() {
        Danger.died(book, "Gravel", "Shadow Assassin");
        assertNull(Danger.warning(book, "Gravel"));
        assertNull(Danger.warning(book, "Museum"));
    }

    @Test
    void saysHowManyTimesAndByWhom() {
        Danger.died(book, "Gravel", "Shadow Assassin");
        Danger.died(book, "Gravel", "Shadow Assassin");
        Danger.died(book, "Gravel", "Crypt Lurker");
        assertEquals("Você já morreu 3 vezes aqui. Quem mais mata: Shadow Assassin", Danger.warning(book, "Gravel"));
        Words.use("en", "");
        assertEquals("You have died here 3 times. Deadliest: Shadow Assassin", Danger.warning(book, "Gravel"));
        Words.use("pt", "");
    }

    @Test
    void withoutARepeatedKillerItOnlyCounts() {
        Danger.died(book, "Gravel", "Shadow Assassin");
        Danger.died(book, "Gravel", "Crypt Lurker");
        assertEquals("Você já morreu 2 vezes aqui.", Danger.warning(book, "Gravel"));
    }

    @Test
    void fallsAreNotAMob() {
        Danger.died(book, "Gravel", "");
        Danger.died(book, "Gravel", "");
        assertEquals("Você já morreu 2 vezes aqui.", Danger.warning(book, "Gravel"));
    }

    @Test
    void placesFromTheDeadliest() {
        Danger.died(book, "Museum", "Zombie");
        for (int i = 0; i < 3; i++) Danger.died(book, "F7 Boss", "Goldor");
        Danger.died(book, "F7 Boss", "Necron");
        assertEquals(List.of(new Danger.Place("F7 Boss", 4, "Goldor"), new Danger.Place("Museum", 1, "")), Danger.places(book));
    }

    @Test
    void aBarInTheNameDoesNotMixPlaces() {
        Danger.died(book, "A|B", "C");
        assertEquals("A B", Danger.places(book).getFirst().name());
        Danger.died(book, "", "C");
        assertEquals(1, Danger.places(book).size());
    }
}
