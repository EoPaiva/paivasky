package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;

/**
 * O analisador de DNA: em cada coluna, as quatro cores trocam de lugar até cada cor formar um caminho contínuo.
 * As pontas não mudam. Conta feita como no SkyHanni (LGPL-2.1).
 */
public final class DnaBoard {
    public static final int COLUMNS = 9;
    public static final int ROWS = 4;
    private static final int NEVER = 1000;
    private static final List<int[]> ORDERS = new ArrayList<>();

    static { order(new int[] {0, 1, 2, 3}, 0); }

    private DnaBoard() { }

    private static void order(int[] a, int from) {
        if (from == ROWS) ORDERS.add(a.clone());
        for (int i = from; i < ROWS; i++) {
            swap(a, from, i);
            order(a, from + 1);
            swap(a, from, i);
        }
    }

    private static void swap(int[] a, int i, int j) {
        int keep = a[i];
        a[i] = a[j];
        a[j] = keep;
    }

    /** @return as trocas {coluna, linha, linha}, no menor número possível; nulo se o quadro não tem as quatro cores em cada coluna ou não tem saída */
    public static List<int[]> solve(int[][] board) {
        for (int[] column : board) {
            int seen = 0;
            for (int color : column) seen |= color < 0 ? 0 : 1 << color;
            if (seen != 15) return null;
        }
        int middle = COLUMNS - 2;
        int[][] cost = new int[middle][ORDERS.size()];
        int[][] from = new int[middle][ORDERS.size()];
        for (int i = 0; i < middle; i++) for (int p = 0; p < ORDERS.size(); p++) {
            int[] now = apply(board[i + 1], ORDERS.get(p));
            int own = swaps(board[i + 1], now).size();
            cost[i][p] = NEVER;
            if (i == 0) {
                if (joins(board[0], now)) cost[0][p] = own;
                continue;
            }
            for (int q = 0; q < ORDERS.size(); q++) {
                if (cost[i - 1][q] + own >= cost[i][p] || !joins(apply(board[i], ORDERS.get(q)), now)) continue;
                cost[i][p] = cost[i - 1][q] + own;
                from[i][p] = q;
            }
        }
        int best = -1;
        for (int p = 0; p < ORDERS.size(); p++) {
            if (cost[middle - 1][p] < NEVER && joins(apply(board[COLUMNS - 2], ORDERS.get(p)), board[COLUMNS - 1])
                    && (best < 0 || cost[middle - 1][p] < cost[middle - 1][best])) best = p;
        }
        if (best < 0) return null;
        List<int[]> all = new ArrayList<>();
        for (int i = middle - 1; i >= 0; i--) {
            int column = i + 1;
            all.addAll(0, swaps(board[column], apply(board[column], ORDERS.get(best))).stream().map(s -> new int[] {column, s[0], s[1]}).toList());
            best = from[i][best];
        }
        return all;
    }

    private static int[] apply(int[] column, int[] order) {
        int[] now = new int[ROWS];
        for (int i = 0; i < ROWS; i++) now[i] = column[order[i]];
        return now;
    }

    /** Cada cor continua na mesma linha ou em uma vizinha. */
    static boolean joins(int[] a, int[] b) {
        for (int i = 0; i < ROWS; i++) {
            boolean ok = false;
            for (int j = Math.max(0, i - 1); j <= Math.min(ROWS - 1, i + 1); j++) ok |= b[j] == a[i];
            if (!ok) return false;
        }
        return true;
    }

    private static List<int[]> swaps(int[] now, int[] want) {
        int[] a = now.clone();
        List<int[]> all = new ArrayList<>();
        for (int i = 0; i < ROWS; i++) for (int j = i + 1; a[i] != want[i]; j++) if (a[j] == want[i]) {
            swap(a, i, j);
            all.add(new int[] {i, j});
            break;
        }
        return all;
    }
}
