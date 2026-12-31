package com.exemplo.paivapack.core;

/** A curva da Critter Capsule, medida pelo Sparkling Mutuals (LGPL-2.1) com o jogador parado. Nos outros casos é uma estimativa. */
public final class CapsulePath {
    /** Até onde ela é desenhada, em blocos na direção em que se olha. */
    public static final int REACH = 50;
    /** Os primeiros blocos ficam na cara do jogador. */
    public static final int FIRST = 2;
    private static final double SPEED = 0.8482482249942948;
    private static final double PULL = -0.020085553311180723;

    private CapsulePath() { }

    /** Quanto ela já caiu depois de avançar tantos blocos na direção do olhar. */
    public static double fall(double blocks) {
        double n = blocks / SPEED;
        return n <= 1 ? 0 : 0.5 * PULL * n * (n - 1);
    }
}
