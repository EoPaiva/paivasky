package com.exemplo.paivapack.core;

import java.util.Map;

/** Para onde ir por causa de uma comissão das Dwarven Mines. */
public final class Commissions {
    private static final Map<String, int[]> PLACES = Map.of(
            "Lava Springs", new int[] {60, 197, -15}, "Cliffside Veins", new int[] {40, 128, 40},
            "Rampart's Quarry", new int[] {-100, 150, -20}, "Upper Mines", new int[] {-130, 174, -50},
            "Royal Mines", new int[] {130, 154, 30}, "Glacite Walker", new int[] {0, 128, 150});

    private Commissions() { }

    /** Em ordem alfabética. */
    public static Map<String, int[]> places() { return new java.util.TreeMap<>(PLACES); }

    /** Nulo se dá para fazer em qualquer lugar. */
    public static int[] place(String commission) {
        for (Map.Entry<String, int[]> e : PLACES.entrySet()) if (commission.startsWith(e.getKey())) return e.getValue();
        return null;
    }
}
