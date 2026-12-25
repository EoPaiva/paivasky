package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Door;
import com.exemplo.paivapack.core.DungeonGrid.Mark;
import com.exemplo.paivapack.core.DungeonGrid.Room;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class NextRoomTest {
    private static final byte BROWN = 63;

    private static Cell cell(int col) { return new Cell(col, 0); }

    /** Salas de um quadrado em fila, cada uma com porta para a próxima. */
    private static DungeonGrid row(byte door, Mark... marks) {
        List<Room> rooms = new ArrayList<>();
        List<Door> doors = new ArrayList<>();
        for (int i = 0; i < marks.length; i++) {
            rooms.add(new Room(i == 0 ? DungeonGrid.ENTRANCE : BROWN, List.of(cell(i)), marks[i]));
            if (i > 0) doors.add(new Door(cell(i - 1), false, door));
        }
        return new DungeonGrid(0, 0, 16, rooms, doors);
    }

    private static Integer to(DungeonGrid grid, int me, Integer... team) {
        NextRoom next = NextRoom.of(grid, cell(me), java.util.Arrays.stream(team).map(NextRoomTest::cell).toList(), r -> true);
        return next == null ? null : next.way().getLast().col();
    }

    @Test
    void theNearestOpenRoom() {
        DungeonGrid grid = row(BROWN, Mark.NONE, Mark.DONE, Mark.NONE, Mark.CLOSED);
        NextRoom next = NextRoom.of(grid, cell(0), List.of(), r -> false);
        assertEquals(2, next.doors());
        assertEquals(List.of(cell(0), cell(1), cell(2)), next.way());
    }

    @Test
    void firstFinishWhereYouAre() { assertNull(to(row(BROWN, Mark.NONE, Mark.NONE, Mark.NONE), 1)); }

    @Test
    void notWhereSomeoneAlreadyIs() {
        assertEquals(0, to(row(BROWN, Mark.DONE, Mark.PERFECT, Mark.PERFECT, Mark.NONE), 1, 3)); // sobra a sala limpa com secrets
        assertEquals(4, to(row(BROWN, Mark.NONE, Mark.NONE, Mark.PERFECT, Mark.PERFECT, Mark.NONE), 2, 1));
    }

    @Test
    void aFriendWhoIsCloserGetsIt() {
        // A 1 e a 5 estão a duas de mim, mas o amigo está ao lado da 1
        assertEquals(5, to(row(BROWN, Mark.NONE, Mark.NONE, Mark.PERFECT, Mark.PERFECT, Mark.PERFECT, Mark.NONE), 3, 2));
    }

    @Test
    void aLockedDoorStopsTheWay() {
        assertNull(to(row(DungeonGrid.WITHER, Mark.NONE, Mark.NONE), 0));
        assertNull(to(row(DungeonGrid.BLOOD, Mark.NONE, Mark.NONE), 0));
    }

    @Test
    void nobodyKnowsWhatIsBehindAClosedRoom() { assertEquals(1, to(row(BROWN, Mark.NONE, Mark.CLOSED, Mark.NONE), 0)); }

    private static int leap(DungeonGrid grid, int me, Integer... team) {
        return NextRoom.leap(grid, cell(me), java.util.Arrays.stream(team).map(c -> c == null ? null : cell(c)).toList());
    }

    @Test
    void leapToWhoIsNextToAFreeRoom() {
        // Eu na entrada; a sala livre é a 6
        DungeonGrid grid = row(BROWN, Mark.NONE, Mark.DONE, Mark.DONE, Mark.DONE, Mark.DONE, Mark.NONE, Mark.NONE);
        assertEquals(1, leap(grid, 0, 1, 5));
        assertEquals(1, leap(grid, 0, null, 5));
        assertEquals(-1, leap(grid, 4, 1, 5)); // já estou ali do lado
        assertEquals(-1, leap(row(BROWN, Mark.NONE, Mark.DONE, Mark.DONE), 0, 2)); // não sobrou nenhuma
    }

    @Test
    void aLockedDoorIsAGoodReasonToLeap() {
        DungeonGrid grid = row(BROWN, Mark.NONE, Mark.DONE, Mark.NONE);
        DungeonGrid locked = new DungeonGrid(0, 0, 16, grid.rooms(), List.of(new Door(cell(0), false, DungeonGrid.WITHER), new Door(cell(1), false, BROWN)));
        assertEquals(0, leap(locked, 0, 1));
    }

    @Test
    void secretsComeAfterTheRooms() {
        DungeonGrid grid = row(BROWN, Mark.NONE, Mark.DONE, Mark.PERFECT);
        assertEquals(1, to(grid, 0));
        assertNull(NextRoom.of(grid, cell(0), List.of(), r -> false));
        assertNull(to(grid, 9));
    }

    @Test
    void theRoomBehindADoorIsTheOneFarFromTheEntrance() {
        DungeonGrid grid = row(DungeonGrid.WITHER, Mark.NONE, Mark.NONE, Mark.CLOSED);
        assertEquals(cell(2), grid.beyond(grid.doors().get(1)));
        assertEquals(cell(1), grid.beyond(grid.doors().get(0)));
        DungeonGrid lost = new DungeonGrid(0, 0, 16, grid.rooms().subList(1, 3), grid.doors().subList(1, 2));
        assertNull(lost.beyond(lost.doors().getFirst())); // sem a entrada não dá para saber
        assertEquals(cell(2), lost.beyond(lost.doors().getFirst(), cell(1))); // mas de onde o jogador está, dá
        assertEquals(cell(1), lost.beyond(lost.doors().getFirst(), cell(2)));
    }

    /** Quatro salas em volta de um quadrado: dá para chegar aos dois lados da porta sem passar por ela. */
    @Test
    void aRoundTripStillKnowsWhichSideThePlayerIsOn() {
        List<DungeonGrid.Room> rooms = new ArrayList<>();
        for (int c = 0; c < 2; c++) for (int r = 0; r < 2; r++) rooms.add(new DungeonGrid.Room((byte) 63, List.of(new DungeonGrid.Cell(c, r)), Mark.NONE));
        DungeonGrid.Door locked = new DungeonGrid.Door(new DungeonGrid.Cell(0, 0), true, DungeonGrid.WITHER);
        DungeonGrid grid = new DungeonGrid(0, 0, 16, rooms, List.of(locked, new DungeonGrid.Door(new DungeonGrid.Cell(0, 0), false, (byte) 63),
                new DungeonGrid.Door(new DungeonGrid.Cell(1, 0), true, (byte) 63), new DungeonGrid.Door(new DungeonGrid.Cell(0, 1), false, (byte) 63)));
        assertEquals(new DungeonGrid.Cell(0, 1), grid.beyond(locked, new DungeonGrid.Cell(0, 0)));
        assertEquals(new DungeonGrid.Cell(0, 0), grid.beyond(locked, new DungeonGrid.Cell(0, 1)));
        assertNull(grid.beyond(locked, new DungeonGrid.Cell(1, 1)));
    }
}
