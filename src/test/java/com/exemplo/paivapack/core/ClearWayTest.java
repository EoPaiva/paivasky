package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Door;
import com.exemplo.paivapack.core.DungeonGrid.Mark;
import com.exemplo.paivapack.core.DungeonGrid.Room;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ClearWayTest {
    private static final byte BROWN = 63;

    private static Cell cell(int col) { return new Cell(col, 0); }

    /** Salas em fila; a primeira é a entrada. @param doors a cor da porta antes de cada uma, a partir da segunda */
    private static DungeonGrid row(byte[] doors, Mark... marks) {
        List<Room> rooms = new ArrayList<>();
        List<Door> all = new ArrayList<>();
        for (int i = 0; i < marks.length; i++) {
            rooms.add(new Room(i == 0 ? DungeonGrid.ENTRANCE : BROWN, List.of(cell(i)), marks[i]));
            if (i > 0) all.add(new Door(cell(i - 1), false, doors[i - 1]));
        }
        return new DungeonGrid(0, 0, 16, rooms, all);
    }

    private static final byte[] OPEN = {BROWN, BROWN, BROWN, BROWN};

    /** A coluna da sala para onde a porta leva, vindo da esquerda; -1 sem rota. */
    private static int to(DungeonGrid grid, int me, Integer... team) {
        DoorWay way = ClearWay.of(grid, cell(me), java.util.Arrays.stream(team).map(ClearWayTest::cell).toList(), d -> true);
        if (way == null) return -1;
        return way.cells().getLast().equals(way.door().from()) ? way.door().to().col() : way.door().from().col();
    }

    @Test void theNearestRoomToClear() {
        assertEquals(2, to(row(OPEN, Mark.NONE, Mark.DONE, Mark.NONE, Mark.CLOSED), 0), "a limpa, mesmo com secrets, fica para trás");
        assertEquals(3, to(row(OPEN, Mark.NONE, Mark.PERFECT, Mark.DONE, Mark.CLOSED), 2));
    }

    @Test void theWholeWayGoesThroughTheRoomsBetween() {
        DoorWay way = ClearWay.of(row(OPEN, Mark.NONE, Mark.DONE, Mark.DONE, Mark.NONE), cell(0), List.of(), d -> true);
        assertEquals(List.of(cell(0), cell(1), cell(2)), way.cells());
        assertEquals(cell(3), way.door().to());
    }

    @Test void notTheRoomOfAFriendUnlessItIsTheLast() {
        assertEquals(4, to(row(OPEN, Mark.NONE, Mark.NONE, Mark.DONE, Mark.DONE, Mark.NONE), 2, 1));
        assertEquals(1, to(row(OPEN, Mark.NONE, Mark.NONE, Mark.DONE), 2, 1), "só sobrou a dele: ajudar");
    }

    @Test void withNothingInReachTheLockedDoor() {
        assertEquals(2, to(row(new byte[] {BROWN, DungeonGrid.WITHER}, Mark.NONE, Mark.DONE, Mark.CLOSED), 0));
        assertEquals(1, to(row(new byte[] {BROWN, DungeonGrid.WITHER}, Mark.NONE, Mark.NONE, Mark.CLOSED), 0), "primeiro o que dá para limpar");
    }

    @Test void everythingClear() { assertNull(ClearWay.of(row(OPEN, Mark.NONE, Mark.DONE, Mark.PERFECT), cell(1), List.of(), d -> true)); }

    @Test void theRoomIsClearOnlyWithTheMark() {
        DungeonGrid grid = row(OPEN, Mark.NONE, Mark.NONE, Mark.DONE);
        assertTrue(ClearWay.left(grid, cell(1)));
        assertFalse(ClearWay.left(grid, cell(2)));
        assertFalse(ClearWay.left(grid, cell(0)), "a entrada não tem o que limpar");
        assertFalse(ClearWay.left(grid, cell(9)));
    }

    // ---- limpar primeiro, secrets depois

    private static int first(DungeonGrid grid, int me, Integer... team) {
        DoorWay way = ClearWay.first(grid, cell(me), java.util.Arrays.stream(team).map(ClearWayTest::cell).toList());
        return way == null ? -1 : way.door().to().col();
    }

    @Test void onlyTheRoomsNearbyHoldTheSecrets() {
        assertEquals(2, first(row(OPEN, Mark.NONE, Mark.DONE, Mark.NONE), 1));
        assertEquals(-1, first(row(OPEN, Mark.NONE, Mark.DONE, Mark.DONE, Mark.DONE, Mark.NONE), 0), "a quatro portas: antes, os secrets daqui");
        assertEquals(4, first(row(OPEN, Mark.NONE, Mark.DONE, Mark.DONE, Mark.DONE, Mark.NONE), 1));
    }

    @Test void aFriendsRoomOrALockedDoorDoNotHoldThem() {
        assertEquals(-1, first(row(OPEN, Mark.NONE, Mark.DONE, Mark.NONE), 1, 2));
        assertEquals(-1, first(row(new byte[] {BROWN, DungeonGrid.WITHER}, Mark.NONE, Mark.DONE, Mark.CLOSED), 1));
        assertEquals(-1, first(row(OPEN, Mark.NONE, Mark.DONE, Mark.PERFECT), 1), "tudo limpo");
    }
}
