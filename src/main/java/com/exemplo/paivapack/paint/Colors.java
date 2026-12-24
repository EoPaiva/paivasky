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

    /** As dezesseis cores do jogo, de 0 a f, clareadas o bastante para ler sem caixa atrás. */
    private static final int[] CODES = {0x8C8C8C, 0x7C8CFF, 0x5FCB6F, 0x55C8C8, 0xF07070, 0xD77BE0, 0xFFC04D, 0xC4C4C4, 0x969696, 0x8F9BFF, 0x7DF08A, 0x7DEBF5, 0xFF8080, 0xFF97F5, 0xFFF08A, 0xFFFFFF};

    private Colors() { }

    /** @return -1 quando a letra não é uma cor */
    static int code(char c) {
        int i = Character.digit(c, 16);
        return i < 0 ? -1 : CODES[i];
    }

    public static int argb(double alpha, int rgb) { return (int) Math.round(Math.clamp(alpha, 0, 1) * 255) << 24 | rgb; }
}
