package com.exemplo.paivapack.paint;

/** A sombra suave que deixa o texto legível em cima de qualquer lugar do jogo, sem caixa atrás. */
final class Shadow {
    private Shadow() { }

    static int margin(int px) { return Math.clamp(Math.round(px * 0.32F) + 2, 5, 14); }

    /** Junta uma sombra curta, que recorta a letra, e uma larga, que escurece em volta. */
    static byte[] of(byte[] alpha, int w, int h, int px) {
        int margin = margin(px);
        int sw = w + margin * 2;
        int sh = h + margin * 2;
        float[] near = new float[sw * sh];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) near[(y + margin + 1) * sw + x + margin] = (alpha[y * w + x] & 255) / 255F;
        }
        float[] far = near.clone();
        blur(near, sw, sh, 1);
        int reach = Math.max(1, (margin - 1) / 2);
        blur(far, sw, sh, reach);
        blur(far, sw, sh, reach);
        byte[] out = new byte[sw * sh];
        for (int i = 0; i < out.length; i++) {
            float a = Math.min(1, near[i] * 1.5F) * 0.55F;
            float b = Math.min(1, far[i] * 1.7F) * 0.5F;
            out[i] = (byte) Math.round((1 - (1 - a) * (1 - b)) * 255);
        }
        return out;
    }

    private static void blur(float[] p, int w, int h, int radius) {
        float[] line = new float[Math.max(w, h)];
        for (int y = 0; y < h; y++) pass(p, line, y * w, 1, w, radius);
        for (int x = 0; x < w; x++) pass(p, line, x, w, h, radius);
    }

    private static void pass(float[] p, float[] line, int start, int stride, int count, int radius) {
        float sum = 0;
        for (int i = 0; i < Math.min(radius, count); i++) sum += p[start + i * stride];
        for (int i = 0; i < count; i++) {
            if (i + radius < count) sum += p[start + (i + radius) * stride];
            if (i - radius - 1 >= 0) sum -= p[start + (i - radius - 1) * stride];
            line[i] = sum / (radius * 2 + 1);
        }
        for (int i = 0; i < count; i++) p[start + i * stride] = line[i];
    }
}
