package com.exemplo.paivapack.core;

import java.util.Map;

/** Para onde ir por causa de uma comissão das Dwarven Mines. */
public final class Commissions {
    private static final Map<String, int[]> PLACES = Map.of(
            "Lava Springs", new int[] {60, 197, -15}, "Cliffside Veins", new int[] {40, 128, 40},
            "Rampart's Quarry", new int[] {-100, 150, -20}, "Upper Mines", new int[] {-130, 174, -50},
            "Royal Mines", new int[] {130, 154, 30}, "Glacite Walker", new int[] {0, 128, 150});
    private static final int[][] EMISSARIES = {{58, 198, -8}, {42, 134, 22}, {-72, 153, -10}, {-132, 174, -50}, {171, 150, 31},
            {-37, 200, -131}, {89, 198, -92}};

    private Commissions() { }

    /** Em ordem alfabética. */
    public static Map<String, int[]> places() { return new java.util.TreeMap<>(PLACES); }

    /** Nulo se dá para fazer em qualquer lugar. */
    public static int[] place(String commission) {
        for (Map.Entry<String, int[]> e : PLACES.entrySet()) if (commission.startsWith(e.getKey())) return e.getValue();
        return null;
    }

    /** O emissário mais perto, para entregar. */
    public static int[] emissary(double x, double y, double z) {
        int[] best = EMISSARIES[0];
        for (int[] e : EMISSARIES) if (distance(e, x, y, z) < distance(best, x, y, z)) best = e;
        return best;
    }

    private static double distance(int[] p, double x, double y, double z) {
        return Math.pow(p[0] - x, 2) + Math.pow(p[1] - y, 2) + Math.pow(p[2] - z, 2);
    }
}
