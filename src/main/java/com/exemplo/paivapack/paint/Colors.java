package com.exemplo.paivapack.paint;

/** As cores do pacote. Tudo é branco, menos o que avisa alguma coisa. */
public final class Colors {
    public static final int WHITE = 0xFFFFFF;
    public static final int BLACK = 0x000000;
    /** Texto de apoio sobre fundo preto. */
    public static final int DIM = 0x9A9A9A;
    public static final int READY = 0x9BE8BF;
    public static final int DANGER = 0xFF8A8A;
    public static final int MYTHIC = 0xF5B3EC;
    /** A cor da lua da ilha, a única da marca. */
    public static final int MOON = 0xC9B8FF;

    private Colors() { }

    public static int argb(double alpha, int rgb) { return (int) Math.round(Math.clamp(alpha, 0, 1) * 255) << 24 | rgb; }
}
