package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class DoorKeyTest {
    @Test
    void theKeyIsHeldUntilADoorOpens() {
        DoorKey key = new DoorKey();
        assertFalse(key.held());
        key.read("RIGHT CLICK on a WITHER door to open it. This key can only be used to open 1 door!");
        assertTrue(key.held());
        key.read("Ana: opened a WITHER door!");
        assertTrue(key.held(), "alguém só escreveu isso");
        key.read("Ana opened a WITHER door!");
        assertFalse(key.held());
        key.read("RIGHT CLICK on the BLOOD DOOR to open it. This key can only be used to open 1 door!");
        assertTrue(key.held());
        key.read("The BLOOD DOOR has been opened!");
        assertFalse(key.held());
    }

    private static DoorKey key(String door) {
        DoorKey key = new DoorKey();
        key.read("RIGHT CLICK on " + door + " to open it. This key can only be used to open 1 door!");
        return key;
    }

    @Test
    void theWayGoesThroughOpenRoomsToTheDoorTheKeyOpens() {
        DungeonGrid.Cell a = new DungeonGrid.Cell(0, 0), b = new DungeonGrid.Cell(1, 0), c = new DungeonGrid.Cell(2, 0), d = new DungeonGrid.Cell(2, 1);
        DungeonGrid grid = new DungeonGrid(5, 5, 16, List.of(new DungeonGrid.Room((byte) 63, List.of(a), DungeonGrid.Mark.NONE), new DungeonGrid.Room((byte) 66, List.of(b, c), DungeonGrid.Mark.NONE),
                new DungeonGrid.Room(DungeonGrid.UNKNOWN, List.of(d), DungeonGrid.Mark.CLOSED)),
                List.of(new DungeonGrid.Door(a, false, (byte) 63), new DungeonGrid.Door(c, true, DungeonGrid.WITHER)));
        DoorWay way = DoorWay.of(grid, a, key("a WITHER door"));
        assertEquals(List.of(a, b, c), way.cells());
        assertEquals(1, way.rooms());
        assertEquals(3, way.points().size());
        assertArrayEquals(new double[] {-168.5, -184.5}, way.points().getFirst());
        assertArrayEquals(new double[] {-120.5, -168.5}, way.points().getLast());
        assertNull(DoorWay.of(grid, a, key("the BLOOD DOOR")), "a chave de sangue não abre essa");
        assertNull(DoorWay.of(grid, a, new DoorKey()), "sem chave não há caminho");
    }

    @Test
    void aDoorIsInTheMiddleOfTheWallBetweenTwoRooms() {
        assertArrayEquals(new int[] {-138, -154}, new DungeonGrid.Door(new DungeonGrid.Cell(1, 1), false, DungeonGrid.WITHER).corner());
        assertArrayEquals(new int[] {-154, -138}, new DungeonGrid.Door(new DungeonGrid.Cell(1, 1), true, DungeonGrid.BLOOD).corner());
        assertEquals(List.of(DungeonGrid.WITHER, DungeonGrid.BLOOD), MapSample.grid().doors().stream().filter(DungeonGrid.Door::locked).map(DungeonGrid.Door::color).toList());
    }
}
