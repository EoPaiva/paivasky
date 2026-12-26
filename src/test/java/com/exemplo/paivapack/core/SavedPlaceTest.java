package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SavedPlaceTest {
    private static List<String> names(List<SavedPlace> all) { return all.stream().map(p -> p.name).toList(); }

    @Test
    void theSamePlaceIsRenamedAndNotRepeated() {
        List<SavedPlace> all = new ArrayList<>();
        SavedPlace.save(all, new SavedPlace("Casa", 1, 70, -5, "Hub"));
        SavedPlace.save(all, new SavedPlace("Loja", 1, 70, -5, "Hub"));
        assertEquals(List.of("Loja"), names(all));
        SavedPlace.save(all, new SavedPlace("Outra ilha", 1, 70, -5, "The Park"));
        SavedPlace.save(all, new SavedPlace("Outra altura", 1, 71, -5, "Hub"));
        assertEquals(3, all.size());
    }

    @Test
    void theIslandYouAreOnComesFirst() {
        List<SavedPlace> all = List.of(new SavedPlace("a", 1, 1, 1, "The Park"), new SavedPlace("b", 2, 1, 1, "Hub"), new SavedPlace("c", 3, 1, 1, "Garden"), new SavedPlace("d", 4, 1, 1, "Hub"), new SavedPlace("e", 5, 1, 1, "The Park"));
        assertEquals(List.of("b", "d", "c", "a", "e"), names(SavedPlace.sorted(all, "Hub")));
        assertEquals(List.of("a", "e", "c", "b", "d"), names(SavedPlace.sorted(all, "The Park")));
    }

    @Test
    void aBrokenFileDoesNotBreakTheGame() {
        assertTrue(SavedPlace.clean(null).isEmpty());
        SavedPlace empty = new SavedPlace(null, 1, 2, 3, null);
        List<SavedPlace> all = SavedPlace.clean(new ArrayList<>(Arrays.asList(null, empty)));
        assertEquals(1, all.size());
        assertEquals("", all.getFirst().name + all.getFirst().area);
    }

    @Test
    void itIsStillThereTheNextTimeTheGameOpens(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("config.json");
        Config c = Config.load(file, folder.resolve("nada.json"));
        SavedPlace.save(c.places, new SavedPlace("Casa", 1, 70, -5, "Hub"));
        c.save();
        List<SavedPlace> again = Config.load(file, folder.resolve("nada.json")).places;
        assertEquals(1, again.size());
        assertTrue(again.getFirst().name.equals("Casa") && again.getFirst().at(1, 70, -5, "Hub"));
    }

    @Test
    void theFieldTakesWhatPeopleType() {
        for (String t : new String[] {"123 70 -111", "x: 123, y: 70, z: -111", "123,70,-111", " 123/70/-111 ", "Ana: 123 70 -111"}) {
            Coords c = Coords.typed(t);
            assertEquals("123 70 -111", c.x() + " " + c.y() + " " + c.z(), t);
        }
        assertEquals(26, Coords.typed("25/12/26").z()); // aqui só pode ser um lugar
        for (String t : new String[] {"", "123 70", "casa", "123 900 5"}) assertNull(Coords.typed(t), t);
    }
}
