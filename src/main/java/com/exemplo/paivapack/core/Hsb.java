package com.exemplo.paivapack.core;

/** Matiz, saturação e brilho, de 0 a 1: mais fácil de escolher com a mão do que vermelho, verde e azul. */
public record Hsb(float hue, float saturation, float brightness) {
    public static Hsb of(int rgb) {
        float r = (rgb >> 16 & 255) / 255F;
        float g = (rgb >> 8 & 255) / 255F;
        float b = (rgb & 255) / 255F;
        float most = Math.max(r, Math.max(g, b));
        float range = most - Math.min(r, Math.min(g, b));
        float hue = range == 0 ? 0 : most == r ? (g - b) / range : most == g ? 2 + (b - r) / range : 4 + (r - g) / range;
        return new Hsb((hue / 6 + 1) % 1, most == 0 ? 0 : range / most, most);
    }

    public int rgb() { return channel(5) << 16 | channel(3) << 8 | channel(1); }

    private int channel(int n) {
        float k = (n + hue * 6) % 6;
        return Math.round(255 * (brightness - brightness * saturation * Math.clamp(Math.min(k, 4 - k), 0, 1)));
    }
}
