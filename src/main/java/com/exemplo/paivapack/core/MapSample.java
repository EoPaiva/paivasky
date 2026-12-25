package com.exemplo.paivapack.core;

/** Um mapa de mentira, com um pouco de tudo, para o jogador ver os ajustes fora da dungeon. */
public final class MapSample {
    private static final int SIZE = 128;
    /** Esquerda, alto, largura, altura e cor de cada pedaço. */
    private static final int[][] PARTS = {{5, 5, 16, 16, 30}, {21, 10, 4, 6, 63}, {25, 5, 36, 16, 63}, {61, 10, 4, 6, 66}, {65, 5, 16, 16, 66}, {70, 10, 6, 6, 18},
            {30, 21, 6, 4, 63}, {25, 25, 16, 16, 63}, {30, 30, 6, 6, 34}, {41, 30, 4, 6, 119}, {45, 25, 36, 36, 63}, {85, 5, 16, 56, 63}, {90, 30, 6, 6, 30},
            {30, 41, 6, 4, 82}, {25, 45, 16, 16, 82}, {10, 41, 6, 4, 62}, {5, 25, 16, 16, 63}, {5, 45, 16, 16, 62}, {5, 65, 56, 16, 63}, {5, 65, 16, 36, 63},
            {65, 65, 16, 16, 74}, {85, 65, 16, 16, 85}, {70, 61, 6, 4, 63}, {90, 61, 6, 4, 85}, {25, 85, 16, 16, 18}, {30, 81, 6, 4, 18}};
    private static DungeonGrid grid;

    private MapSample() { }

    public static DungeonGrid grid() {
        if (grid != null) return grid;
        byte[] map = new byte[SIZE * SIZE];
        for (int[] p : PARTS) for (int y = p[1]; y < p[1] + p[3]; y++) for (int x = p[0]; x < p[0] + p[2]; x++) map[y * SIZE + x] = (byte) p[4];
        return grid = DungeonGrid.of(map, SIZE);
    }

    /** O que dizer de uma sala: o nome e os secrets, inventados. */
    public static String[] room(DungeonGrid.Room r) {
        int n = Math.floorMod(r.cells().getFirst().hashCode(), 4);
        String[] names = {"Altar", "Dino Site", "Cages", "Red Blue"};
        return new String[] {names[n], r.color() == 63 ? (n + 1) + "/" + (n + 3) : ""};
    }
}
