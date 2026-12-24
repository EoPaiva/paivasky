package com.exemplo.paivapack.core;

/** Contas dos mobs do Watcher, em ticks. Os tempos foram medidos pelo NoammAddons (GPL-3.0). */
public final class BloodSpawn {
    private static final int FLIGHT = 38;
    /** Na primeira leva o Watcher joga devagar. */
    private static final int SLOW = 40;
    /** Da porta aberta até a primeira leva poder morrer: entrada e andares de 1 a 7. */
    private static final int[] MOVES = {480, 580, 500, 500, 500, 470, 470, 420};

    private BloodSpawn() { }

    /** Quantos blocos a cabeça voa até o lugar em que o mob nasce. */
    public static double reach(boolean first) { return first ? 16.1 : 11.9; }

    /** Quanto falta para nascer; negativo depois disso. */
    public static long left(long started, long now, boolean first) { return FLIGHT + (first ? SLOW : 0) - (now - started); }

    /** @param floor como "E", "F7" ou "M3" */
    public static int move(String floor) {
        int n = floor.length() < 2 ? 0 : floor.charAt(1) - '0';
        return n < 0 || n >= MOVES.length ? MOVES[0] : MOVES[n];
    }
}
