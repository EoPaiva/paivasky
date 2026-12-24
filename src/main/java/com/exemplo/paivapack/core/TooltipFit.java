package com.exemplo.paivapack.core;

/** Onde fica uma descrição que não cabe na tela, e de que tamanho. */
public final class TooltipFit {
    /** Espaço entre a descrição e a borda da tela, já com a moldura do jogo. */
    public static final int EDGE = 6;

    private TooltipFit() { }

    public static boolean over(float length, int screen) { return length + 2 * EDGE > screen; }

    /** Até onde dá para rolar. */
    public static float limit(float length, int screen) { return Math.max(0, length + 2 * EDGE - screen); }

    /** @param natural onde o jogo põe; só muda o que não cabe, que começa na margem */
    public static float start(float natural, float length, int screen, float offset) { return over(length, screen) ? EDGE - offset : natural; }

    /** O passo que ainda faz diferença nesta escala da interface: da metade ao dobro. */
    public static int step(int gui, int step) { return Math.clamp(step, (gui + 1) / 2 - gui, gui); }

    /** Cada passo é um pixel a mais ou a menos por ponto da letra, para ela nunca borrar. */
    public static float scale(int gui, int step) { return (gui + step(gui, step)) / (float) gui; }
}
