package com.exemplo.paivapack.core;

import java.util.Arrays;
import java.util.List;

/** O caminho do silverfish, firme enquanto ele desliza: só é refeito quando ele para em outro lugar ou o tabuleiro muda. */
public final class SlideRoute {
    private boolean[][] wall;
    private List<int[]> way = List.of();
    private int[] at;

    /** Uma olhada por vez. @param now a cópia do tabuleiro @return as paradas que faltam, da última dele em diante */
    public List<int[]> look(boolean[][] now, int row, int column) {
        int[] here = {row, column};
        boolean rests = Arrays.equals(here, at);
        at = here;
        if (!Arrays.deepEquals(wall, now)) {
            wall = now;
            way = Boards.slide(wall, row, column);
        } else if (way.size() > 1 && Arrays.equals(way.get(1), here)) {
            way = way.subList(1, way.size());
        } else if (way.isEmpty() || !Arrays.equals(way.getFirst(), here)) {
            if (rests) way = Boards.slide(wall, row, column);
            else if (!onTheWay(row, column)) way = List.of(); // foi para outro lado: espera ele parar
        }
        return way;
    }

    private boolean onTheWay(int row, int column) {
        if (way.size() < 2) return false;
        int[] a = way.get(0);
        int[] b = way.get(1);
        return row >= Math.min(a[0], b[0]) && row <= Math.max(a[0], b[0]) && column >= Math.min(a[1], b[1]) && column <= Math.max(a[1], b[1]);
    }
}
