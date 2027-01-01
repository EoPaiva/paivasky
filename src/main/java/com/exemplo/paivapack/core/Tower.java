package com.exemplo.paivapack.core;

/** As contas do feixe de luz em cima de um lugar, como o de um beacon. */
public final class Tower {
    /** Quantos aparecem de uma vez, os mais perto: um monte deles não aponta nada. */
    public static final int MOST = 12;
    /** Quanto ele sobe, em blocos. */
    public static final double TALL = 300;
    /** Metade da largura de perto, e quanto dela cada bloco de distância pede para não virar um fio. */
    private static final double HALF = 0.2;
    private static final double PER_BLOCK = 0.0035;

    private Tower() { }

    /** O pé do feixe: o próprio lugar ou, além do alcance do jogo, um ponto na mesma direção dentro dele. */
    public static double[] pull(double eyeX, double eyeY, double eyeZ, double x, double y, double z, double reach) {
        double away = Math.hypot(x - eyeX, z - eyeZ);
        if (away <= reach) return new double[] {x, y, z};
        double part = reach / away;
        return new double[] {eyeX + (x - eyeX) * part, eyeY + (y - eyeY) * part, eyeZ + (z - eyeZ) * part};
    }

    public static double half(double away, double width) { return Math.max(HALF, away * PER_BLOCK) * width; }

    /** Quanto dele aparece a esta distância: chegando, some para não tapar o lugar. */
    public static double near(double away) { return Math.clamp((away - 2) / 5, 0, 1); }
}
