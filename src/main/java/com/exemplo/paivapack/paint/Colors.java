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

    private static final int[] GAME = {0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA, 0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555,
            0xFF55FF, 0xFFFF55, 0xFFFFFF};

    private Colors() { }

    /** @return -1 quando a letra não é uma cor */
    static int code(char c) {
        int i = Character.digit(c, 16);
        return i < 0 ? -1 : CODES[i];
    }

    public static int argb(double alpha, int rgb) { return (int) Math.round(Math.clamp(alpha, 0, 1) * 255) << 24 | rgb; }

    /** As cores do jogo, na versão mais suave do mod. Uma cor livre só é clareada quando não daria para ler. */
    public static int soft(int rgb) {
        for (int i = 0; i < GAME.length; i++) if (GAME[i] == rgb) return CODES[i];
        double light = (0.3 * (rgb >> 16 & 255) + 0.59 * (rgb >> 8 & 255) + 0.11 * (rgb & 255)) / 255;
        if (light >= 0.42) return rgb;
        double mix = (0.42 - light) / (1 - light);
        int soft = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int part = rgb >> shift & 255;
            soft |= (int) Math.round(part + (255 - part) * mix) << shift;
        }
        return soft;
    }
}
