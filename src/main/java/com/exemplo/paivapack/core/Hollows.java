package com.exemplo.paivapack.core;

/** O mapa das Crystal Hollows visto de cima. Os lugares estão em {@link HollowsPlace}. */
public final class Hollows {
    private static final double MIN = 202;
    private static final double MAX = 823;

    private Hollows() { }

    /** De 0 a 1 no mapa. Vale para x e para z. */
    public static double map(double v) { return Math.clamp((v - MIN) / (MAX - MIN), 0, 1); }
}
