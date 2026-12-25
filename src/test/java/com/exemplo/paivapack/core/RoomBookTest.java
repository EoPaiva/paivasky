package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RoomBookTest {
    @Test
    void clockAddsTheVisits() {
        RoomClock clock = new RoomClock();
        clock.at("Market-5", 0);
        clock.secrets(2, 5);
        clock.at("Market-5", 4000);
        clock.at(null, 10_000);
        clock.secrets(9, 9);
        clock.at("Hall", 20_000);
        clock.at("Market-5", 21_000);
        clock.secrets(5, 5);
        clock.at("Market-5", 25_000);
        assertEquals(14_000, clock.time());
        assertEquals(List.of(new RunLog.Visit("Market-5", 14_000, 5, 5)), clock.visits(), "passar por uma sala não conta");
    }

    @Test
    void remembersEachRoom() {
        RoomBook book = new RoomBook(new Notebook());
        book.visit(new RunLog.Visit("Market-5", 30_000, 5, 5));
        book.visit(new RunLog.Visit("Market-5", 10_000, 2, 5));
        book.visit(new RunLog.Visit("Hall", 50_000, 0, 0));
        book.missed("Market-5", "1,70,3");
        assertEquals(0, book.forgets("Market-5", "1,70,3"), "uma vez pode ser azar");
        book.missed("Market-5", "1,70,3");
        assertEquals(2, book.forgets("Market-5", "1,70,3"));
        assertEquals(List.of(new RoomBook.Room("Hall", 1, 50_000, 0, 0), new RoomBook.Room("Market-5", 2, 20_000, 30_000, 2)), book.rooms());
        for (int i = 0; i < 6; i++) book.visit(new RunLog.Visit("Market-5", 10_000, 5, 5));
        assertEquals(0, book.forgets("Market-5", "1,70,3"), "ele aprendeu");
        assertEquals("Lava Ravine", RoomBook.name("Lava-Ravine-6"));
    }

    @Test
    void notesTravelBetweenFriends() {
        Map<String, List<RoomNote>> mine = new LinkedHashMap<>();
        RoomNote.put(mine, "Market-5", new RoomNote(1, 70, 3, "alavanca atrás da água"));
        RoomNote.put(mine, "Market-5", new RoomNote(1, 70, 3, "outra"));
        RoomNote.put(mine, "Market-5", new RoomNote(2, 70, 3, "pérola"));
        assertEquals(2, mine.get("Market-5").size());
        assertEquals(mine, RoomNote.read(" " + RoomNote.share("Market-5", mine.get("Market-5")) + "\n"));
        assertTrue(RoomNote.read("PSN1:???").isEmpty());
        assertTrue(RoomNote.read("oi").isEmpty());
        assertTrue(RoomNote.read(RoomNote.share("Hall", List.of(new RoomNote(0, 0, 0, "§cmal"), new RoomNote(0, 0, 1, " ")))).isEmpty());
    }
}
