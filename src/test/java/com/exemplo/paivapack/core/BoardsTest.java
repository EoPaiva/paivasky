package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class BoardsTest {
    private static boolean[][] grid(String... rows) {
        boolean[][] g = new boolean[rows.length][rows[0].length()];
        for (int r = 0; r < rows.length; r++) for (int c = 0; c < rows[0].length(); c++) g[r][c] = rows[r].charAt(c) == '#';
        return g;
    }

    private static void covers(boolean[][] wall) {
        List<int[]> path = Assertions.assertTimeoutPreemptively(Duration.ofSeconds(3), () -> Boards.iceFill(wall));
        int free = 0;
        for (boolean[] row : wall) for (boolean w : row) if (!w) free++;
        Set<Integer> seen = new HashSet<>();
        for (int i = 0; i < path.size(); i++) {
            int[] p = path.get(i);
            assertTrue(!wall[p[0]][p[1]] && seen.add(p[0] * 10 + p[1]), "parede ou repetida");
            if (i > 0) assertEquals(1, Math.abs(p[0] - path.get(i - 1)[0]) + Math.abs(p[1] - path.get(i - 1)[1]));
        }
        assertEquals(free, path.size());
        assertArrayEquals(new int[] {wall.length - 1, wall.length / 2}, path.getFirst());
        assertArrayEquals(new int[] {0, wall.length / 2}, path.getLast());
    }

    @Test
    void iceFillStepsOnEverything() {
        // Ida e volta entre casas pares e ímpares: só alguns tabuleiros têm solução
        covers(grid("..#", "...", "#.."));
        covers(grid(".....", ".....", ".....", ".....", "....."));
        covers(grid("#.....#", ".......", ".......", ".......", ".......", ".......", "......."));
        covers(grid(".......", ".......", "..#....", ".......", "....#..", ".......", "......."));
    }

    /** Os andares que existem de verdade na sala. */
    @Test
    void iceFillSolvesEveryRealFloor() {
        String[] floors = {"#.. #.. #.#", "#.. ... ..#", "..# ..# #.#", "..# ... #..",
            "##... #..#. ..... ..#.. #....", "##... ..... ...#. .#... .....", "..... ..##. ..... .##.. .....", "..... ...#. ..... ..#.. .....",
            "..... ..... .##.. ..... .....", "..... ..... ..##. ..... .....",
            "..#.#.. ..#.... ....... ....... ..###.. ....... .......", "..#...# ....... ...#... .####.. ...#... ...#.#. .......",
            "..#...# ....... ...#... ....... ....##. ...#... .......", "..#.... ....##. ....... .##.... ..#.... ....#.. ....#..",
            "..#.... ....... ...##.. ....... ....... ....... #......"};
        for (String f : floors) covers(grid(f.split(" ")));
    }

    @Test
    void iceFillGivesUpWhenImpossible() { assertEquals(List.of(), Boards.iceFill(grid("...", ".#.", "..."))); }

    @Test
    void silverfishSlidesUntilItHits() {
        List<int[]> path = Boards.slide(grid(".....", ".....", ".....", "#....", "...#."), 4, 0);
        assertEquals(3, path.size());
        assertArrayEquals(new int[] {4, 2}, path.get(1));
        assertArrayEquals(new int[] {0, 2}, path.getLast());
        assertEquals(List.of(), Boards.slide(grid("###", "...", "..."), 2, 0));
    }

    @Test
    void boxesPrefersTheOpenWay() {
        List<int[]> free = Boards.boxes(grid("###.", "###.", "###."));
        assertEquals(3, free.size());
        assertEquals(3, free.getFirst()[1]);
        List<int[]> push = Boards.boxes(grid("....", "####", "...."));
        assertEquals(0, push.getLast()[0]);
    }

    @Test
    void ticTacToeBlocksAndWins() {
        assertArrayEquals(new int[] {0, 2}, Boards.ticTacToe(new char[][] {{'X', 'X', 0}, {0, 'O', 0}, {0, 0, 0}}));
        assertArrayEquals(new int[] {1, 2}, Boards.ticTacToe(new char[][] {{'X', 'X', 0}, {'O', 'O', 0}, {'X', 0, 0}}));
    }

    /** Contra qualquer jogada do outro lado, da primeira à última: nunca perde. */
    @Test
    void ticTacToeNeverLoses() {
        int[] games = {0};
        play(new char[3][3], 0, games);
        assertTrue(games[0] > 50, "jogos: " + games[0]);
    }

    private static void play(char[][] board, int count, int[] games) {
        char won = Boards.winner(board);
        if (won != 0 || count == 9) {
            assertTrue(won != 'X', "perdeu");
            games[0]++;
            return;
        }
        if (count % 2 == 1) {
            int[] m = Boards.ticTacToe(board);
            board[m[0]][m[1]] = 'O';
            play(board, count + 1, games);
            board[m[0]][m[1]] = 0;
            return;
        }
        for (int i = 0; i < 9; i++) {
            if (board[i / 3][i % 3] != 0) continue;
            board[i / 3][i % 3] = 'X';
            play(board, count + 1, games);
            board[i / 3][i % 3] = 0;
        }
    }

    @Test
    void beamsPassThroughTheCreeper() {
        List<int[]> pairs = Boards.beams(new double[] {0.5, 5.5, 0.5}, List.of(new int[] {-10, 5, 0}, new int[] {0, 5, -10}, new int[] {10, 5, 0},
                new int[] {0, 5, 10}, new int[] {9, 0, 9}));
        assertEquals(2, pairs.size());
        for (int[] p : pairs) assertEquals(2, p[1] - p[0]);
    }

    private static String arrows(String... rows) {
        char[][] g = new char[5][5];
        for (int r = 0; r < 5; r++) for (int c = 0; c < 5; c++) g[r][c] = rows[r].charAt(c) == '.' ? 0 : rows[r].charAt(c);
        StringBuilder out = new StringBuilder();
        for (int[] row : Boards.arrows(g)) {
            for (int t : row) out.append(t < 0 ? "." : t == 7 ? "U" : t == 3 ? "D" : t == 5 ? "L" : "R");
            out.append(' ');
        }
        return out.toString().strip();
    }

    @Test
    void arrowsFollowTheWayToTheRedWool() {
        assertEquals("RRD.. U.D.. ..D.. ..D.U ..RRU", arrows("aaa..", "a.a..", "s.a.e", "..a.a", "..aaa"));
        assertEquals("DLL.. D.U.. ..... ..D.U ..RRU", arrows("aaa..", "a.a..", "e.s.e", "..a.a", "..aaa"));
        assertEquals(".RD.. ..RR. .RU.. ..RR. .RU..", arrows("saa..", "..aae", "saa..", "..aae", "saa.."));
        assertEquals(".RRR. ..... .RRR. ..... .RRR.", arrows("saaae", ".....", "saaae", ".....", "saaae"));
    }
}
