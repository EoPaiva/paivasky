package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import org.junit.jupiter.api.Test;

class SlideRouteTest {
    private final SlideRoute route = new SlideRoute();

    private static boolean[][] board() {
        String[] rows = {".....", ".....", ".....", "#....", "...#."};
        boolean[][] wall = new boolean[5][5];
        for (int r = 0; r < 5; r++) for (int c = 0; c < 5; c++) wall[r][c] = rows[r].charAt(c) == '#';
        return wall;
    }

    @Test
    void theWayDoesNotJumpWhileItSlides() {
        List<int[]> way = route.look(board(), 4, 0);
        assertEquals(3, way.size());
        assertSame(way, route.look(board(), 4, 1), "no meio do deslize o caminho é o mesmo");
        way = route.look(board(), 4, 2);
        assertEquals(2, way.size(), "chegou: a próxima batida aparece na hora");
        assertArrayEquals(new int[] {4, 2}, way.getFirst());
    }

    @Test
    void aWrongHitIsSolvedAgainWhenItStops() {
        route.look(board(), 4, 2);
        assertEquals(List.of(), route.look(board(), 4, 1), "foi para outro lado: nada até ele parar");
        assertEquals(List.of(), route.look(board(), 4, 0));
        assertEquals(3, route.look(board(), 4, 0).size());
    }

    @Test
    void theBoardThatArrivesLateIsSolvedAgain() {
        assertEquals(List.of(), route.look(new boolean[][] {{true, true, true}, {false, false, false}, {false, false, false}}, 2, 0));
        assertEquals(3, route.look(board(), 4, 0).size());
    }
}
