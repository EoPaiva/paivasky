package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Mark;
import com.exemplo.paivapack.core.DungeonGrid.Room;
import java.util.List;
import org.junit.jupiter.api.Test;

class DungeonGridTest {
    private final byte[] map = new byte[128 * 128];

    private void fill(int x, int y, int w, int h, int color) {
        for (int i = y; i < y + h; i++) for (int k = x; k < x + w; k++) map[i * 128 + k] = (byte) color;
    }

    private Room at(DungeonGrid g, int col, int row) {
        return g.rooms().stream().filter(r -> r.cells().contains(new Cell(col, row))).findFirst().orElseThrow();
    }

    @Test
    void readsRoomsDoorsAndMarks() {
        fill(5, 5, 16, 16, 30); // entrada
        fill(21, 10, 4, 6, 63); // porta
        fill(25, 5, 36, 16, 63); // sala de dois quadrados
        fill(30, 10, 6, 6, 34); // limpa
        fill(5, 25, 16, 16, 66); // enigma
        fill(10, 30, 6, 6, 18); // errado
        fill(25, 25, 16, 16, 85); // fechada
        fill(30, 30, 6, 6, 119);
        fill(30, 21, 6, 4, 119); // porta do Wither
        DungeonGrid g = DungeonGrid.of(map, 128);
        assertEquals(5, g.left());
        assertEquals(5, g.top());
        assertEquals(16, g.room());
        assertEquals(4, g.rooms().size());
        assertEquals(Mark.NONE, at(g, 0, 0).mark());
        assertEquals(Mark.DONE, at(g, 2, 0).mark());
        assertEquals(2, at(g, 1, 0).cells().size());
        assertArrayEquals(new float[] {1.5F, 0}, at(g, 1, 0).center());
        assertEquals(Mark.FAILED, at(g, 0, 1).mark());
        assertEquals(Mark.CLOSED, at(g, 1, 1).mark());
        assertEquals(List.of(new DungeonGrid.Door(new Cell(0, 0), false, (byte) 63), new DungeonGrid.Door(new Cell(1, 0), true, (byte) 119)), g.doors());
    }

    @Test
    void anLShapedRoomIsMarkedAtItsCorner() {
        fill(11, 11, 18, 18, 30);
        fill(33, 11, 40, 18, 63);
        fill(55, 11, 18, 40, 63);
        fill(61, 17, 6, 6, 30);
        DungeonGrid g = DungeonGrid.of(map, 128);
        assertEquals(18, g.room());
        Room l = at(g, 1, 0);
        assertEquals(3, l.cells().size());
        assertEquals(Mark.PERFECT, l.mark());
        assertArrayEquals(new float[] {2, 0}, l.center());
    }

    @Test
    void smallFloorsStartOneRoomIn() {
        fill(22, 11, 18, 18, 30);
        DungeonGrid g = DungeonGrid.of(map, 128);
        assertEquals(22, g.left());
        assertEquals(11, g.top());
        assertEquals(22 + 0.5F * 22, g.x(-184), 0.01);
    }

    @Test
    void anythingElseIsNotADungeon() {
        assertNull(DungeonGrid.of(map, 128));
        fill(40, 40, 6, 6, 30);
        assertNull(DungeonGrid.of(map, 128));
    }
}
