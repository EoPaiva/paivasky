package com.exemplo.paivapack.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/** Os enigmas de tabuleiro da dungeon. As posições são {linha, coluna}; a linha 0 é a saída. */
public final class Boards {
    private static final int[][] SIDES = {{-1, 0}, {0, -1}, {0, 1}, {1, 0}};
    private static final int LIMIT = 300_000;
    private static final int STRAIGHTER = 40_000;

    private Boards() { }

    // ---- gelo: passar uma vez por cada casa, do meio da última linha ao meio da primeira

    /** Com menos curvas é mais fácil de andar: depois da primeira resposta ainda procura uma mais reta, por pouco tempo. */
    public static List<int[]> iceFill(boolean[][] wall) {
        int n = wall.length;
        int free = 0;
        for (boolean[] row : wall) for (boolean w : row) if (!w) free++;
        if (wall[n - 1][n / 2] || wall[0][n / 2]) return List.of();
        Fill f = new Fill(wall, new boolean[n][n]);
        f.used[n - 1][n / 2] = true;
        f.path.addLast(new int[] {n - 1, n / 2});
        f.go(free - 1, 0, 0);
        return f.best;
    }

    private static final class Fill {
        final boolean[][] wall;
        final boolean[][] used;
        final Deque<int[]> path = new ArrayDeque<>();
        List<int[]> best = List.of();
        int turns = Integer.MAX_VALUE;
        int budget = LIMIT;

        Fill(boolean[][] wall, boolean[][] used) {
            this.wall = wall;
            this.used = used;
        }

        void go(int left, int side, int turned) {
            int[] at = path.getLast();
            int n = wall.length;
            boolean out = at[0] == 0 && at[1] == n / 2;
            if (left == 0 && out) {
                best = List.copyOf(path);
                turns = turned;
                budget = Math.min(budget, STRAIGHTER);
            }
            if (left == 0 || out || budget-- <= 0 || stranded(wall, used, at)) return;
            for (int i = 0; i < SIDES.length; i++) {
                int s = (side + i) % SIDES.length; // primeiro, seguir reto
                int more = turned + (i == 0 ? 0 : 1);
                int r = at[0] + SIDES[s][0];
                int c = at[1] + SIDES[s][1];
                if (more >= turns || !open(wall, r, c) || used[r][c]) continue;
                used[r][c] = true;
                path.addLast(new int[] {r, c});
                go(left - 1, s, more);
                path.removeLast();
                used[r][c] = false;
            }
        }
    }

    /** Uma casa que não é a saída precisa de uma entrada e uma saída livres. */
    private static boolean stranded(boolean[][] wall, boolean[][] used, int[] at) {
        int n = wall.length;
        for (int r = 0; r < n; r++) {
            for (int c = 0; c < n; c++) {
                if (wall[r][c] || used[r][c]) continue;
                int ways = r == 0 && c == n / 2 ? 1 : 0;
                for (int[] d : SIDES) {
                    int y = r + d[0];
                    int x = c + d[1];
                    if (open(wall, y, x) && (!used[y][x] || y == at[0] && x == at[1])) ways++;
                }
                if (ways < 2) return true;
            }
        }
        return false;
    }

    private static boolean open(boolean[][] wall, int r, int c) {
        return r >= 0 && c >= 0 && r < wall.length && c < wall[0].length && !wall[r][c];
    }

    // ---- silverfish: desliza até bater

    /** As paradas até a saída, no meio da linha 0, incluindo onde ele está. Vazio se não há caminho. */
    public static List<int[]> slide(boolean[][] wall, int row, int column) {
        int n = wall.length;
        int m = wall[0].length;
        if (!open(wall, row, column)) return List.of();
        Map<Integer, Integer> from = new HashMap<>(Map.of(row * m + column, -1));
        Deque<Integer> queue = new ArrayDeque<>(from.keySet());
        while (!queue.isEmpty()) {
            int here = queue.poll();
            if (here / m == 0 && Math.abs(here % m - m / 2) <= 1) {
                List<int[]> path = new ArrayList<>();
                for (int p = here; p >= 0; p = from.get(p)) path.addFirst(new int[] {p / m, p % m});
                return path;
            }
            for (int[] d : SIDES) {
                int r = here / m;
                int c = here % m;
                while (open(wall, r + d[0], c + d[1])) {
                    r += d[0];
                    c += d[1];
                }
                if (from.putIfAbsent(r * m + c, here) == null) queue.add(r * m + c);
            }
        }
        return List.of();
    }

    // ---- caixas: chegar à linha 0 empurrando o mínimo

    private record Push(long boxes, int at, int cost, Push before) { }

    /** Por onde andar da última linha até a linha 0, em um tabuleiro de até 8x8. */
    public static List<int[]> boxes(boolean[][] box) { return boxes(box, -1, -1); }

    /** @param row onde o jogador está, ou negativo se ainda não entrou */
    public static List<int[]> boxes(boolean[][] box, int row, int column) {
        int n = box.length;
        int m = box[0].length;
        long start = 0;
        for (int i = 0; i < n * m; i++) if (box[i / m][i % m]) start |= 1L << i;
        PriorityQueue<Push> queue = new PriorityQueue<>(Comparator.comparingInt(Push::cost));
        if (row >= 0 && row < n && column >= 0 && column < m && !box[row][column]) queue.add(new Push(start, row * m + column, 0, null));
        else for (int c = 0; c < m; c++) if (!box[n - 1][c]) queue.add(new Push(start, (n - 1) * m + c, Math.abs(c - m / 2), null));
        Map<Long, java.util.Set<Integer>> seen = new HashMap<>();
        for (int tries = 0; !queue.isEmpty() && tries < LIMIT; tries++) {
            Push p = queue.poll();
            if (!seen.computeIfAbsent(p.boxes, k -> new java.util.HashSet<>()).add(p.at)) continue;
            if (p.at < m) {
                List<int[]> path = new ArrayList<>();
                for (Push q = p; q != null; q = q.before) path.addFirst(new int[] {q.at / m, q.at % m});
                return path;
            }
            for (int[] d : SIDES) {
                int r = p.at / m + d[0];
                int c = p.at % m + d[1];
                if (r < 0 || c < 0 || r >= n || c >= m) continue;
                long there = 1L << r * m + c;
                if ((p.boxes & there) == 0) {
                    queue.add(new Push(p.boxes, r * m + c, p.cost + 1, p));
                    continue;
                }
                int r2 = r + d[0];
                int c2 = c + d[1];
                if (r2 < 0 || c2 < 0 || r2 >= n || c2 >= m || (p.boxes & 1L << r2 * m + c2) != 0) continue;
                queue.add(new Push(p.boxes & ~there | 1L << r2 * m + c2, r * m + c, p.cost + 6, p));
            }
        }
        return List.of();
    }

    // ---- jogo da velha

    /** A melhor jogada para O, ou nulo se acabou. As casas vazias valem 0. */
    public static int[] ticTacToe(char[][] board) {
        int[] best = null;
        int top = Integer.MIN_VALUE;
        for (int i = 0; i < 9; i++) {
            if (board[i / 3][i % 3] != 0) continue;
            board[i / 3][i % 3] = 'O';
            int score = value(board, false, 1);
            board[i / 3][i % 3] = 0;
            if (score > top) {
                top = score;
                best = new int[] {i / 3, i % 3};
            }
        }
        return best;
    }

    private static int value(char[][] b, boolean mine, int depth) {
        char won = winner(b);
        if (won != 0) return won == 'O' ? 20 - depth : depth - 20;
        int best = mine ? -100 : 100;
        boolean moved = false;
        for (int i = 0; i < 9; i++) {
            if (b[i / 3][i % 3] != 0) continue;
            moved = true;
            b[i / 3][i % 3] = mine ? 'O' : 'X';
            int score = value(b, !mine, depth + 1);
            b[i / 3][i % 3] = 0;
            best = mine ? Math.max(best, score) : Math.min(best, score);
        }
        return moved ? best : 0;
    }

    /** 'X', 'O' ou 0. */
    public static char winner(char[][] b) {
        for (int i = 0; i < 3; i++) {
            if (b[i][0] != 0 && b[i][0] == b[i][1] && b[i][1] == b[i][2]) return b[i][0];
            if (b[0][i] != 0 && b[0][i] == b[1][i] && b[1][i] == b[2][i]) return b[0][i];
        }
        boolean cross = b[0][0] == b[1][1] && b[1][1] == b[2][2] || b[0][2] == b[1][1] && b[1][1] == b[2][0];
        return cross ? b[1][1] : 0;
    }

    // ---- setas do andar 7

    /**
     * Para onde cada seta deve apontar.
     *
     * @param grid 'a' é seta, 's' é a lã verde, 'e' é a lã vermelha
     * @return 7 para cima, 5 para a esquerda, 1 para a direita, 3 para baixo, ou -1 onde não há seta ou caminho
     */
    public static int[][] arrows(char[][] grid) {
        int n = grid.length;
        int[] codes = {7, 5, 1, 3}; // mesma ordem de SIDES
        int[][] far = new int[n][n];
        int[][] turn = new int[n][n];
        Deque<int[]> queue = new ArrayDeque<>();
        for (int i = 0; i < n * n; i++) {
            turn[i / n][i % n] = -1;
            far[i / n][i % n] = grid[i / n][i % n] == 'e' ? 0 : Integer.MAX_VALUE;
            if (grid[i / n][i % n] == 'e') queue.add(new int[] {i / n, i % n});
        }
        while (!queue.isEmpty()) {
            int[] p = queue.poll();
            for (int[] d : SIDES) {
                int r = p[0] + d[0];
                int c = p[1] + d[1];
                if (r < 0 || c < 0 || r >= n || c >= n || grid[r][c] != 'a' || far[r][c] != Integer.MAX_VALUE) continue;
                far[r][c] = far[p[0]][p[1]] + 1;
                queue.add(new int[] {r, c});
            }
        }
        for (int i = 0; i < n * n; i++) {
            int r = i / n;
            int c = i % n;
            if (grid[r][c] != 'a') continue;
            for (int k = 0; k < 4 && turn[r][c] < 0; k++) {
                int y = r + SIDES[k][0];
                int x = c + SIDES[k][1];
                if (y >= 0 && x >= 0 && y < n && x < n && far[y][x] != Integer.MAX_VALUE && far[y][x] == far[r][c] - 1) turn[r][c] = codes[k];
            }
        }
        return turn;
    }

    // ---- creeper: pares de lanternas cuja linha passa por ele

    /** Até quatro pares de índices, do mais certo ao menos. */
    public static List<int[]> beams(double[] creeper, List<int[]> lamps) {
        record Pair(int a, int b, double off) { }
        List<Pair> all = new ArrayList<>();
        for (int a = 0; a < lamps.size(); a++) {
            for (int b = a + 1; b < lamps.size(); b++) all.add(new Pair(a, b, away(creeper, lamps.get(a), lamps.get(b))));
        }
        all.sort(Comparator.comparingDouble(Pair::off));
        List<int[]> chosen = new ArrayList<>();
        java.util.Set<Integer> used = new java.util.HashSet<>();
        for (Pair p : all) {
            if (chosen.size() == 5 || p.off > 2 || used.contains(p.a) || used.contains(p.b)) continue;
            used.add(p.a);
            used.add(p.b);
            chosen.add(new int[] {p.a, p.b});
        }
        return chosen;
    }

    /** Distância do ponto ao segmento entre os centros dos dois blocos. */
    public static double away(double[] p, int[] a, int[] b) {
        double[] d = new double[3];
        double[] v = new double[3];
        double dot = 0;
        double length = 0;
        for (int i = 0; i < 3; i++) {
            d[i] = b[i] - a[i];
            v[i] = p[i] - a[i] - 0.5;
            dot += d[i] * v[i];
            length += d[i] * d[i];
        }
        double t = length == 0 ? 0 : Math.clamp(dot / length, 0, 1);
        double sum = 0;
        for (int i = 0; i < 3; i++) sum += Math.pow(v[i] - d[i] * t, 2);
        return Math.sqrt(sum);
    }
}
