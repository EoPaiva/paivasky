package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Acha o baú das Mines of Divan pela distância que o detector mostra. Os baús nascem sempre nos mesmos lugares. */
public final class MetalDetector {
    private static final Pattern DISTANCE = Pattern.compile("TREASURE: (\\d+(?:\\.\\d+)?)m");
    private static final double TOLERANCE = 0.25;
    /** Do Keeper até o centro da estrutura. */
    private static final Map<String, int[]> KEEPERS = Map.of("Keeper of Diamond", new int[] {33, 3}, "Keeper of Lapis", new int[] {-33, -3},
            "Keeper of Emerald", new int[] {-3, 33}, "Keeper of Gold", new int[] {3, -33});
    /** Lista de pesquisa da comunidade, a mesma do Skyblocker. */
    private static final int[][] CHESTS = {{-38, -22, 26}, {38, -22, -26}, {-40, -22, 18}, {-41, -20, 22}, {-5, -21, 16}, {40, -22, -30},
            {-42, -20, -28}, {-43, -22, -40}, {42, -19, -41}, {43, -21, -16}, {-1, -22, -20}, {6, -21, 28}, {7, -21, 11}, {7, -21, 22},
            {-12, -21, -44}, {12, -22, 31}, {12, -22, -22}, {12, -21, 7}, {12, -21, -43}, {-14, -21, 43}, {-14, -21, 22}, {-17, -21, 20},
            {-20, -22, 0}, {1, -21, 20}, {19, -22, 29}, {20, -22, 0}, {20, -21, -26}, {-23, -22, 40}, {22, -21, -14}, {-24, -22, 12},
            {23, -22, 26}, {23, -22, -39}, {24, -22, 27}, {25, -22, 17}, {29, -21, -44}, {-31, -21, -12}, {-31, -21, -40}, {30, -21, -25},
            {-32, -21, -40}, {-36, -20, 42}, {-37, -21, -14}, {-37, -21, -22}};

    private int[] center;
    private List<int[]> possible = new ArrayList<>();

    /** Negativo se a barra de ação não fala do tesouro. */
    public static double distance(String bar) {
        Matcher m = DISTANCE.matcher(bar);
        return m.find() ? Digits.real(m.group(1)) : -1;
    }

    public boolean ready() { return center != null; }

    public void keeper(String name, int x, int y, int z) {
        int[] offset = KEEPERS.get(name.strip());
        if (offset != null) center = new int[] {x + offset[0], y, z + offset[1]};
    }

    /** Só vale com o jogador parado: a distância chega um pouco depois do movimento. */
    public void measure(double distance, double x, double y, double z) {
        if (center == null) return;
        if (possible.isEmpty()) {
            for (int[] c : CHESTS) possible.add(new int[] {center[0] + c[0], center[1] + c[1], center[2] + c[2]});
        }
        possible.removeIf(p -> Math.abs(Math.sqrt(Math.pow(p[0] - x, 2) + Math.pow(p[1] + 1 - y, 2) + Math.pow(p[2] - z, 2)) - distance)
                >= TOLERANCE);
    }

    public List<int[]> possible() { return possible; }

    public void found() { possible = new ArrayList<>(); }

    public void leave() {
        found();
        center = null;
    }
}
