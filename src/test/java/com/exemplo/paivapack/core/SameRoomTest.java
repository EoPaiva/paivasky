package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Mark;
import com.exemplo.paivapack.core.DungeonGrid.Room;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SameRoomTest {
    private static final byte BROWN = 63;
    private static final Cell A = new Cell(0, 0), B = new Cell(1, 0), C = new Cell(3, 3);

    private static DungeonGrid grid(byte color, Mark mark, Cell... cells) { return new DungeonGrid(0, 0, 16, List.of(new Room(color, List.of(cells), mark), new Room(BROWN, List.of(C), Mark.NONE)), List.of()); }

    /** Olha a cada segundo por trinta segundos. @return quantas vezes avisou */
    private static int told(SameRoom same, DungeonGrid grid, Map<String, Cell> where) {
        int n = 0;
        for (int i = 0; i <= 30; i++) if ("Bia".equals(same.look(grid, where, "eu", i * 1000L))) n++;
        return n;
    }

    @Test void tellsOncePerRoom() {
        SameRoom same = new SameRoom();
        assertEquals(1, told(same, grid(BROWN, Mark.NONE, A, B), Map.of("eu", A, "Bia", B)));
        assertEquals(0, told(same, grid(BROWN, Mark.NONE, A, B), Map.of("eu", A, "Bia", B)));
    }

    @Test void passingThroughDoesNotCount() {
        SameRoom same = new SameRoom();
        DungeonGrid g = grid(BROWN, Mark.NONE, A);
        assertNull(same.look(g, Map.of("eu", A, "Bia", A), "eu", 0));
        assertNull(same.look(g, Map.of("eu", A, "Bia", C), "eu", 11_000));
        assertNull(same.look(g, Map.of("eu", A, "Bia", A), "eu", 12_000));
        assertNull(same.look(g, Map.of("eu", A, "Bia", A), "eu", 23_000));
        assertEquals("Bia", same.look(g, Map.of("eu", A, "Bia", A), "eu", 24_000));
    }

    @Test void someRoomsAreForEveryone() {
        Map<String, Cell> both = Map.of("eu", A, "Bia", A);
        assertEquals(0, told(new SameRoom(), grid(DungeonGrid.BLOOD, Mark.NONE, A), both));
        assertEquals(0, told(new SameRoom(), grid(DungeonGrid.ENTRANCE, Mark.NONE, A), both));
        assertEquals(0, told(new SameRoom(), grid(BROWN, Mark.DONE, A), both));
        assertEquals(0, told(new SameRoom(), grid(BROWN, Mark.NONE, A, B, new Cell(2, 0)), both));
        assertEquals(0, told(new SameRoom(), grid(BROWN, Mark.NONE, A), Map.of("eu", A, "Bia", C)));
    }
}
