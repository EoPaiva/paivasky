package com.exemplo.paivapack.core;

/** A imagem da placa de vídeo no formato que o codificador entende: a luz de cada ponto e a cor de quatro em quatro. */
public final class Yuv {
    private Yuv() { }

    public static int size(int width, int height) { return width * height * 3 / 2; }

    /** @param rgba de baixo para cima, como a placa de vídeo entrega @param to NV12, de cima para baixo */
    public static void from(byte[] rgba, int width, int height, byte[] to) {
        int color = width * height;
        for (int y = 0; y < height; y++) {
            int in = (height - 1 - y) * width * 4;
            int out = y * width;
            for (int x = 0; x < width; x++, in += 4) {
                int r = rgba[in] & 255;
                int g = rgba[in + 1] & 255;
                int b = rgba[in + 2] & 255;
                to[out + x] = (byte) ((47 * r + 157 * g + 16 * b + 128 >> 8) + 16);
            }
            if ((y & 1) != 0) continue;
            int up = (height - 1 - y) * width * 4;
            int down = Math.max(0, height - 2 - y) * width * 4;
            int uv = color + y / 2 * width;
            for (int x = 0; x < width; x += 2) {
                int a = up + x * 4;
                int c = down + x * 4;
                int r = (rgba[a] & 255) + (rgba[a + 4] & 255) + (rgba[c] & 255) + (rgba[c + 4] & 255) >> 2;
                int g = (rgba[a + 1] & 255) + (rgba[a + 5] & 255) + (rgba[c + 1] & 255) + (rgba[c + 5] & 255) >> 2;
                int b = (rgba[a + 2] & 255) + (rgba[a + 6] & 255) + (rgba[c + 2] & 255) + (rgba[c + 6] & 255) >> 2;
                to[uv + x] = (byte) ((-26 * r - 87 * g + 112 * b + 128 >> 8) + 128);
                to[uv + x + 1] = (byte) ((112 * r - 102 * g - 10 * b + 128 >> 8) + 128);
            }
        }
    }

    /** De volta para vermelho, verde e azul, um inteiro por ponto. */
    public static int[] back(byte[] nv12, int width, int height) {
        int[] out = new int[width * height];
        for (int y = 0; y < height; y++) {
            int uv = width * height + y / 2 * width;
            for (int x = 0; x < width; x++) {
                int l = 298 * (Math.max(16, nv12[y * width + x] & 255) - 16) + 128;
                int u = (nv12[uv + (x & ~1)] & 255) - 128;
                int v = (nv12[uv + (x & ~1) + 1] & 255) - 128;
                out[y * width + x] = 0xFF000000 | Math.clamp(l + 459 * v >> 8, 0, 255) << 16 | Math.clamp(l - 55 * u - 136 * v >> 8, 0, 255) << 8 | Math.clamp(l + 541 * u >> 8, 0, 255);
            }
        }
        return out;
    }
}
