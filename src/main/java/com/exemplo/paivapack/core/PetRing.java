package com.exemplo.paivapack.core;

/** As contas da roda de pets: quantos por volta e em qual deles o mouse está. */
public final class PetRing {
    public static final int MOST = 9;

    private PetRing() { }

    /** O menu guarda pets nas sete colunas do meio, da segunda à quinta linha. */
    public static boolean holds(int slot) { return slot >= 10 && slot <= 43 && slot % 9 >= 1 && slot % 9 <= 7; }

    public static int pages(int pets) { return Math.max(1, (pets + MOST - 1) / MOST); }

    /**
     * @param dx do meio da roda até o mouse, para a direita
     * @param dy do meio da roda até o mouse, para baixo
     * @return o pet na direção do mouse, contando do alto no sentido do relógio; -1 no meio da roda
     */
    public static int at(double dx, double dy, int pets, double quiet) {
        if (pets == 0 || Math.hypot(dx, dy) < quiet) return -1;
        return Math.floorMod((int) Math.round(Math.atan2(dx, -dy) / (2 * Math.PI) * pets), pets);
    }
}
