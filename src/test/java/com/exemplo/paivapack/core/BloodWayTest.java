package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Door;
import com.exemplo.paivapack.core.DungeonGrid.Mark;
import com.exemplo.paivapack.core.DungeonGrid.Room;
import java.util.List;
import org.junit.jupiter.api.Test;

class BloodWayTest {
    private static final byte BROWN = 63;

    private static Cell c(int col, int row) { return new Cell(col, row); }

    private static Room room(byte color, Mark mark, Cell... cells) { return new Room(color, List.of(cells), mark); }

    /**
     * Entrada em (0,0). Por cima há duas portas do Wither até o sangue, em (3,0); por baixo a volta é maior e só tem uma.
     */
    private static DungeonGrid grid(boolean lower) {
        List<Room> rooms = List.of(room(DungeonGrid.ENTRANCE, Mark.NONE, c(0, 0)), room(BROWN, Mark.DONE, c(1, 0)), room(BROWN, Mark.CLOSED, c(2, 0)),
                room(DungeonGrid.BLOOD, Mark.CLOSED, c(3, 0)), room(BROWN, Mark.NONE, c(0, 1), c(1, 1), c(2, 1)));
        List<Door> doors = new java.util.ArrayList<>(List.of(new Door(c(0, 0), false, DungeonGrid.WITHER), new Door(c(1, 0), false, DungeonGrid.WITHER), new Door(c(2, 0), false, DungeonGrid.BLOOD)));
        if (lower) {
            doors.add(new Door(c(0, 0), true, BROWN));
            doors.add(new Door(c(2, 0), true, DungeonGrid.WITHER));
        }
        return new DungeonGrid(0, 0, 16, rooms, doors);
    }

    @Test
    void countsTheKeysOnTheWay() {
        BloodWay way = BloodWay.of(grid(false), c(0, 0), d -> true);
        assertEquals(List.of(c(0, 0), c(1, 0), c(2, 0), c(3, 0)), way.cells());
        assertEquals(3, way.keys());
    }

    @Test
    void aLongerWayWithFewerKeysIsBetter() {
        BloodWay way = BloodWay.of(grid(true), c(0, 0), d -> true);
        assertEquals(List.of(c(0, 0), c(0, 1), c(1, 1), c(2, 1), c(2, 0), c(3, 0)), way.cells());
        assertEquals(2, way.keys());
    }

    @Test
    void doesNotCrossTheWholeDungeonToSaveOneKey() {
        List<Room> rooms = new java.util.ArrayList<>(List.of(room(DungeonGrid.ENTRANCE, Mark.NONE, c(0, 0)), room(DungeonGrid.BLOOD, Mark.CLOSED, c(1, 0))));
        List<Door> doors = new java.util.ArrayList<>(List.of(new Door(c(0, 0), false, DungeonGrid.BLOOD)));
        assertEquals(1, BloodWay.of(new DungeonGrid(0, 0, 16, rooms, doors), c(0, 0), d -> true).keys());
        // Entrada (0,0) e sala antes do sangue (0,1): uma porta do Wither direto, ou onze quadrados de volta
        Cell[] loop = {c(1, 0), c(2, 0), c(3, 0), c(4, 0), c(5, 0), c(5, 1), c(5, 2), c(4, 2), c(3, 2), c(2, 2), c(1, 2), c(0, 2)};
        rooms = List.of(room(DungeonGrid.ENTRANCE, Mark.NONE, c(0, 0)), room(BROWN, Mark.CLOSED, loop), room(BROWN, Mark.CLOSED, c(0, 1)), room(DungeonGrid.BLOOD, Mark.CLOSED, c(1, 1)));
        doors = List.of(new Door(c(0, 0), false, BROWN), new Door(c(0, 0), true, DungeonGrid.WITHER), new Door(c(0, 1), true, BROWN), new Door(c(0, 1), false, DungeonGrid.BLOOD));
        BloodWay way = BloodWay.of(new DungeonGrid(0, 0, 16, rooms, doors), c(0, 0), d -> true);
        assertEquals(List.of(c(0, 0), c(0, 1), c(1, 1)), way.cells());
        assertEquals(List.of(doors.get(1), doors.get(3)), way.doors());
    }

    @Test
    void anOpenDoorNeedsNoKey() {
        BloodWay way = BloodWay.of(grid(false), c(0, 0), d -> !d.from().equals(c(0, 0)));
        assertEquals(2, way.keys());
    }

    @Test
    void nothingToShowWhenBloodIsOpenOrOutOfReach() {
        assertNull(BloodWay.of(grid(false), c(0, 0), d -> d.color() != DungeonGrid.BLOOD));
        assertNull(BloodWay.of(grid(false), c(5, 5), d -> true));
        assertNull(BloodWay.of(new DungeonGrid(0, 0, 16, List.of(room(DungeonGrid.ENTRANCE, Mark.NONE, c(0, 0))), List.of()), c(0, 0), d -> true));
        assertNull(BloodWay.of(grid(false), c(0, 1), d -> true), "sem porta que ligue as salas");
    }
}
