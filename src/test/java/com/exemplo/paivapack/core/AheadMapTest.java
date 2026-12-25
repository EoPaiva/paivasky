package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.AheadMap.Between;
import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Mark;
import java.util.List;
import org.junit.jupiter.api.Test;

class AheadMapTest {
    /** Entrada, uma sala de dois quadrados com o segundo desconhecido, um enigma e a do sangue. */
    private static AheadMap map() {
        AheadMap m = new AheadMap();
        m.room(new Cell(0, 0), "Entrance Room");
        m.room(new Cell(1, 0), "Bridges-6");
        m.room(new Cell(2, 0), "");
        m.room(new Cell(1, 1), "Water Puzzle");
        m.room(new Cell(2, 1), "Blood Room");
        m.between(new Cell(0, 0), false, Between.ENTRANCE);
        m.between(new Cell(1, 0), false, Between.JOINED);
        m.between(new Cell(1, 0), true, Between.OPEN);
        m.between(new Cell(2, 0), true, Between.BLOOD);
        return m;
    }

    private static DungeonGrid.Room at(DungeonGrid g, int col, int row) {
        return g.rooms().stream().filter(r -> r.cells().contains(new Cell(col, row))).findFirst().orElse(null);
    }

    @Test void drawsEverythingBeforeTheGameMapExists() {
        AheadMap m = map();
        DungeonGrid g = m.with(null);
        assertEquals(4, g.rooms().size());
        assertEquals(2, at(g, 1, 0).cells().size(), "os dois quadrados são a mesma sala");
        assertEquals("Bridges-6", m.name(new Cell(2, 0)), "o nome vale para a sala toda");
        assertEquals(66, at(g, 1, 1).color(), "enigma");
        assertEquals(DungeonGrid.BLOOD, at(g, 2, 1).color());
        assertEquals(63, at(g, 1, 0).color(), "comum");
        assertEquals(DungeonGrid.ENTRANCE, at(g, 0, 0).color());
        assertEquals(Mark.CLOSED, at(g, 1, 1).mark());
        assertEquals(3, g.doors().size());
        assertTrue(g.doors().stream().anyMatch(d -> d.color() == DungeonGrid.BLOOD && d.from().equals(new Cell(2, 0)) && d.down()));
        int end = g.left() + 2 * g.step() + g.room();
        assertTrue(g.left() > 0 && end < 128, "cabe no mapa: " + g.left() + " a " + end);
    }

    @Test void nothingScannedLeavesTheGameMapAlone() {
        assertNull(new AheadMap().with(null));
        DungeonGrid real = new DungeonGrid(5, 5, 16, List.of(), List.of());
        assertEquals(real, new AheadMap().with(real));
    }

    @Test void theGameMapWinsWhereItKnows() {
        DungeonGrid.Room puzzle = new DungeonGrid.Room((byte) 66, List.of(new Cell(1, 1)), Mark.PERFECT);
        DungeonGrid.Room far = new DungeonGrid.Room((byte) 63, List.of(new Cell(4, 4)), Mark.DONE);
        DungeonGrid.Room closed = new DungeonGrid.Room(DungeonGrid.UNKNOWN, List.of(new Cell(1, 0)), Mark.CLOSED);
        DungeonGrid.Door opened = new DungeonGrid.Door(new Cell(2, 0), true, (byte) 63);
        DungeonGrid.Door grey = new DungeonGrid.Door(new Cell(1, 0), true, DungeonGrid.UNKNOWN);
        DungeonGrid.Door only = new DungeonGrid.Door(new Cell(4, 3), true, (byte) 63);
        DungeonGrid real = new DungeonGrid(5, 5, 16, List.of(puzzle, far, closed), List.of(opened, grey, only));
        DungeonGrid g = map().with(real);
        assertEquals(5, g.left());
        assertEquals(Mark.PERFECT, at(g, 1, 1).mark());
        assertEquals(Mark.DONE, at(g, 4, 4).mark(), "o que só o mapa conhece continua");
        assertEquals(63, at(g, 1, 0).color(), "o mapa ainda não sabe o que é: vale o que foi visto");
        assertEquals(Mark.CLOSED, at(g, 1, 0).mark());
        assertEquals(5, g.rooms().size());
        assertEquals(63, g.doors().stream().filter(d -> d.from().equals(new Cell(2, 0)) && d.down()).findFirst().orElseThrow().color(), "já abriu");
        assertEquals(4, g.doors().size(), "nenhuma porta repetida");
    }

    @Test void knowsWhatIsStillMissing() {
        AheadMap m = new AheadMap();
        assertFalse(m.known(new Cell(3, 3)));
        m.room(new Cell(3, 3), "");
        assertTrue(m.known(new Cell(3, 3)));
        m.empty(new Cell(4, 3));
        assertTrue(m.known(new Cell(4, 3)));
        assertEquals(1, m.with(null).rooms().size(), "um quadrado vazio não é uma sala");
        assertFalse(m.known(new Cell(3, 3), false));
        m.between(new Cell(3, 3), false, Between.EMPTY);
        assertTrue(m.known(new Cell(3, 3), false));
        m.clear();
        assertFalse(m.known(new Cell(3, 3)));
    }

    @Test void colorsByName() {
        assertEquals(62, AheadMap.color("Trap-Very-Hard-3"));
        assertEquals(63, AheadMap.color("Arrow-Trap-1"), "só tem armadilha no nome");
        assertEquals(74, AheadMap.color("Shadow Assassin"));
        assertEquals(82, AheadMap.color("Fairy Room"));
        for (String p : List.of("Ice-Path", "Three-Chests", "Trivia-Room", "Teleport-Pad-Room", "Tic-Tac-Toe-1", "Blaze-Room-1-Low", "Boxes-Room", "Creeper-Room", "Ice-Silverfish-Room")) assertEquals(66, AheadMap.color(p), p);
        assertEquals(DungeonGrid.UNKNOWN, AheadMap.color(""));
    }

    @Test void roofTellsDoorsFromRooms() {
        assertTrue(AheadMap.door(73) && AheadMap.door(74) && AheadMap.door(81) && AheadMap.door(82));
        assertFalse(AheadMap.door(99) || AheadMap.door(0));
    }
}
