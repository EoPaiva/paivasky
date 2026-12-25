package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Door;
import com.exemplo.paivapack.core.DungeonGrid.Mark;
import com.exemplo.paivapack.core.DungeonGrid.Room;
import java.util.List;
import org.junit.jupiter.api.Test;

class RushWayTest {
    private static Room room(int color, Mark mark, Cell... cells) { return new Room((byte) color, List.of(cells), mark); }

    private static Cell c(int col, int row) { return new Cell(col, row); }

    private static final Door PLAIN = new Door(c(0, 0), false, (byte) 63);
    private static final Door WITHER = new Door(c(1, 0), false, DungeonGrid.WITHER);
    private static final Door BLOOD = new Door(c(2, 0), true, DungeonGrid.BLOOD);

    private static DungeonGrid grid(Door... doors) {
        return new DungeonGrid(0, 0, 16, List.of(room(DungeonGrid.ENTRANCE, Mark.DONE, c(0, 0)), room(63, Mark.NONE, c(1, 0)), room(63, Mark.CLOSED, c(2, 0)),
                room(DungeonGrid.BLOOD, Mark.CLOSED, c(2, 1))), List.of(doors));
    }

    @Test void theNextLockedDoorOnTheWayToBlood() {
        DoorWay way = RushWay.of(grid(PLAIN, WITHER, BLOOD), c(0, 0), d -> true);
        assertEquals(WITHER, way.door());
        assertEquals(List.of(c(0, 0), c(1, 0)), way.cells());
        assertEquals(2, way.points().size(), "a porta comum e depois a trancada");
    }

    @Test void anOpenDoorIsPassed() {
        DoorWay way = RushWay.of(grid(PLAIN, WITHER, BLOOD), c(0, 0), d -> d != WITHER);
        assertEquals(BLOOD, way.door());
        assertEquals(List.of(c(0, 0), c(1, 0), c(2, 0)), way.cells());
    }

    @Test void withoutBloodOnTheMapTheNearestLockedDoor() { assertEquals(WITHER, RushWay.of(grid(PLAIN, WITHER), c(0, 0), d -> true).door()); }

    @Test void withoutLockedDoorsTheNearestRoomToOpen() {
        DoorWay way = RushWay.of(grid(PLAIN), c(0, 0), d -> true);
        assertEquals(PLAIN, way.door());
        assertEquals(List.of(c(0, 0)), way.cells());
    }

    @Test void mobsInTheOrderThatEndsAtTheDoor() {
        List<double[]> mobs = List.of(new double[] {20, 70, 0}, new double[] {-3, 70, 0}, new double[] {10, 70, 0});
        assertArrayEquals(new int[] {1, 2, 0}, RushWay.order(new double[] {0, 70, 0}, mobs, new double[] {30, 69, 0}));
        assertArrayEquals(new int[] {0}, RushWay.order(new double[] {0, 70, 0}, mobs.subList(0, 1), null));
        assertEquals(0, RushWay.order(new double[] {0, 70, 0}, List.of(), new double[] {30, 69, 0}).length);
    }

    /** O jogo fechou em 25/12/2026 numa sala com 32 mobs: a porta era o 33º lugar, e a conta só ia até 32. */
    @Test void aRoomFullOfMobsStillHasAnOrder() {
        for (int n : new int[] {12, 31, 32, 33, 63, 64, 65, 90}) {
            List<double[]> mobs = new java.util.ArrayList<>();
            for (int i = 0; i < n; i++) mobs.add(new double[] {i * 37 % 61, 69 + i % 4, i * 53 % 59});
            for (double[] door : new double[][] {null, {30, 69, 0}}) {
                int[] order = RushWay.order(new double[] {0, 70, 0}, mobs, door);
                assertArrayEquals(java.util.stream.IntStream.range(0, n).toArray(), java.util.Arrays.stream(order).sorted().toArray(), n + " mobs, cada um uma vez");
            }
        }
    }

    /** A conta roda quatro vezes por segundo, no fio do jogo. */
    @Test void aRoomFullOfMobsIsQuick() {
        List<double[]> mobs = new java.util.ArrayList<>();
        for (int i = 0; i < 60; i++) mobs.add(new double[] {i * 37 % 61, 69 + i % 4, i * 53 % 59});
        for (int i = 0; i < 30; i++) RushWay.order(new double[] {i, 70, 0}, mobs, new double[] {30, 69, 0});
        long t = System.nanoTime();
        for (int i = 0; i < 20; i++) RushWay.order(new double[] {i, 70, 5}, mobs, new double[] {30, 69, 0});
        long each = (System.nanoTime() - t) / 20;
        System.out.println("ORDEM60 " + each / 1000 + " us");
        assertTrue(each < 20_000_000L, "cada conta levou " + each / 1000 + " us");
    }
}
