package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.Hub.Door;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HubTest {
    private final Hub hub = new Hub(new Commands(new Notebook()));

    @BeforeEach
    void portuguese() { Words.use("pt", ""); }

    @AfterEach
    void back() { Words.use("pt", ""); }

    private static List<String> lines(List<Door> doors) { return doors.stream().map(d -> d.command().line()).toList(); }

    @Test
    void everyDoorOpensOnAClickAndFitsTheScreen() {
        Set<String> seen = new HashSet<>();
        for (Door d : Hub.all()) {
            assertTrue(seen.add(d.command().line()), "repetida: " + d.command().line());
            assertEquals(Commands.How.RUN, d.command().how(), d.command().line());
            assertFalse(d.pt().isBlank() || d.en().isBlank(), d.command().line());
        }
        for (Hub.Group g : Hub.Group.values()) assertTrue(!Hub.of(g).isEmpty() && Hub.of(g).size() <= 10, g + " não cabe na tela pequena");
    }

    @Test
    void findsByCommandByNameAndByWhatItShows() {
        assertEquals("flip", lines(hub.search("/flips")).getFirst());
        assertEquals("runs", lines(hub.search("runs")).getFirst());
        assertEquals("metas", lines(hub.search("met")).getFirst());
        assertEquals("prefeito", lines(hub.search("eleição")).getFirst());
        assertTrue(hub.search("  ").isEmpty());
        assertTrue(hub.search("xyzxyz").isEmpty());
    }

    @Test
    void theMostOpenedComeFirst() {
        assertTrue(hub.favorites(5).isEmpty());
        Door flip = hub.search("flip").getFirst();
        Door runs = hub.search("runs").getFirst();
        hub.used(runs);
        hub.used(flip);
        hub.used(flip);
        assertEquals(List.of("flip", "runs"), lines(hub.favorites(5)));
        assertEquals(List.of("flip"), lines(hub.favorites(1)));
    }
}
