package com.exemplo.paivapack.core;

/** Curvas de movimento. */
public final class Ease {
    private Ease() { }

    /** Sai rápido e pousa devagar. @param t de 0 a 1 */
    public static float expoOut(float t) { return t <= 0 ? 0 : t >= 1 ? 1 : 1 - (float) Math.pow(2, -10 * t); }

    /** Aproxima do alvo sem depender de quantos quadros há por segundo. @param seconds tempo desde a última vez */
    public static float follow(float now, float target, float seconds, float speed) {
        float next = target + (now - target) * (float) Math.exp(-speed * seconds);
        return Math.abs(next - target) < 0.001F ? target : next;
    }
}
