package com.exemplo.paivapack.core;

/** Quais blocos do mapa são de uma porta da dungeon ou de um pilar do Storm. É perguntado para cada bloco desenhado: só contas. */
public final class DoorBlocks {
    private static final int START = -185;
    private static final int STEP = 16;
    private static final int COUNT = 11;
    private static final int FLOOR = 69;
    private static final int TOP = 72;
    /** Os pilares da segunda fase do andar 7, com 7 blocos de lado. Lugares do NoammAddons (GPL-3.0). */
    private static final int[][] PILLARS = {{46, 41}, {46, 65}, {100, 65}, {100, 41}};
    private static final int BASE = 169;
    private static final int HEIGHT = 37;
    private static final int RADIUS = 3;

    private DoorBlocks() { }

    public static boolean door(int x, int y, int z) {
        if (y < FLOOR || y > TOP) return false;
        int column = place(x);
        int row = place(z);
        return column >= 0 && row >= 0 && (column + row) % 2 == 1;
    }

    /** O número do meio de sala ou de vão que está a um bloco daqui; negativo se não há. */
    private static int place(int v) {
        int from = v - START + 1;
        int n = Math.floorDiv(from, STEP);
        return n < 0 || n >= COUNT || Math.floorMod(from, STEP) > 2 ? -1 : n;
    }

    /** @return qual dos quatro pilares, ou -1 */
    public static int pillar(int x, int y, int z) {
        if (y < BASE || y > BASE + HEIGHT) return -1;
        for (int i = 0; i < PILLARS.length; i++) if (Math.abs(x - PILLARS[i][0]) <= RADIUS && Math.abs(z - PILLARS[i][1]) <= RADIUS) return i;
        return -1;
    }
}
