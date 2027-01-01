package com.exemplo.paivapack.core;

/** A versão forte de uma cor clara: o mesmo tom, com mais cor, sem ficar escura contra a noite ou a pedra. */
public final class Vivid {
    /** Menos que isto é branco, cinza ou preto: não há tom para reforçar. */
    private static final double GREY = 0.08;
    private static final double FULL = 0.78;
    private static final double LIGHT = 0.24;

    private Vivid() { }

    public static int of(int rgb) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        int most = Math.max(r, Math.max(g, b)), least = Math.min(r, Math.min(g, b));
        double had = most == 0 ? 0 : (most - least) / (double) most;
        if (had < GREY) return rgb;
        double hue = hue(rgb);
        int out = mix(hue, Math.max(had, FULL));
        // Roxo e azul cheios são escuros para o olho: clareiam até aparecer
        for (double s = FULL; light(out) < LIGHT && s > 0.5; s -= 0.02) out = mix(hue, s);
        return out;
    }

    /** O tom, de 0 a 1. */
    static double hue(int rgb) {
        double r = (rgb >> 16 & 255) / 255.0, g = (rgb >> 8 & 255) / 255.0, b = (rgb & 255) / 255.0;
        double most = Math.max(r, Math.max(g, b)), span = most - Math.min(r, Math.min(g, b));
        if (span == 0) return 0;
        double h = most == r ? (g - b) / span : most == g ? 2 + (b - r) / span : 4 + (r - g) / span;
        return (h / 6 + 1) % 1;
    }

    /** Quanto brilha para o olho, de 0 a 1. */
    static double light(int rgb) { return 0.2126 * linear(rgb >> 16 & 255) + 0.7152 * linear(rgb >> 8 & 255) + 0.0722 * linear(rgb & 255); }

    private static double linear(int part) {
        double v = part / 255.0;
        return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }

    private static int mix(double hue, double full) { return part(hue, full) << 16 | part(hue + 2 / 3.0, full) << 8 | part(hue + 1 / 3.0, full); }

    private static int part(double at, double full) {
        double t = Math.abs((at % 1 + 1) % 1 * 6 - 3) - 1;
        return (int) Math.round(255 * (1 - full * (1 - Math.clamp(t, 0, 1))));
    }
}
