package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PeopleTest {
    private final People people = new People();

    @Test
    void remembersHowTheRunsWent() {
        people.met(List.of("Ana", "Beto"), Map.of("Beto", 3), "F7", 300, 1);
        people.met(List.of("Ana", "Beto"), Map.of("Beto", 2), "M5", 290, 2);
        assertEquals("2 dungeons com você, nunca morreu, média 295", people.get("ana").story());
        assertEquals("2 dungeons com você, 2,5 mortes por corrida, média 295", people.get("Beto").story());
        assertEquals("M5", people.get("Ana").floor);
        assertNull(people.get("Caio"));
        people.met(List.of("Beto"), Map.of("Beto", 1), "F7", 295, 3);
        assertEquals("2", people.get("Beto").deathsText());
    }

    @Test
    void notesStayUntilErased() {
        people.note("Caio", "  bom de Healer ", 5);
        assertEquals("bom de Healer", people.get("caio").note);
        assertEquals(List.of("Caio"), people.list("healer").stream().map(p -> p.name).toList());
        people.note("Caio", "", 6);
        assertNull(people.get("Caio"));
        people.met(List.of("Ana"), Map.of(), "F7", 300, 7);
        people.note("Ana", "x", 8);
        people.note("Ana", "", 9);
        assertNotNull(people.get("Ana"), "as corridas continuam");
    }

    @Test
    void theLastSeenComeFirst() {
        people.met(List.of("Ana"), Map.of(), "F7", 300, 1);
        people.met(List.of("Beto"), Map.of(), "F7", 300, 2);
        assertEquals(List.of("Beto", "Ana"), people.list("").stream().map(p -> p.name).toList());
    }

    @Test
    void oldPeopleWithoutNotesAreForgottenFirst() {
        people.note("Antigo", "amigo", 1);
        for (int i = 0; i < 2100; i++) people.met(List.of("P" + i), Map.of(), "F7", 300, i + 2);
        assertNotNull(people.get("Antigo"));
        assertNull(people.get("P0"));
        assertEquals(2000, people.list("").size());
    }

    @Test
    void survivesTheFile(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("pessoas.json");
        people.met(List.of("Ana"), Map.of("Ana", 1), "F7", 300, 1);
        people.save(file);
        assertEquals(people.get("Ana").story(), People.load(file).get("Ana").story());
        Files.writeString(file, "[null,{\"runs\":3},{\"name\":\"Bia\",\"note\":null}]");
        assertEquals(1, People.load(file).list("").size());
        Files.writeString(file, "{quebrado");
        assertThrows(IOException.class, () -> People.load(file));
    }
}
