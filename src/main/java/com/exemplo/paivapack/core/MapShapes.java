package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;

/** Junta os pontos iguais de um mapa em poucos retângulos, para desenhar rápido. */
public final class MapShapes {
    public record Shape(int x, int y, int w, int h, byte color) { }

    private MapShapes() { }

    /** @param colors um byte por ponto; de 0 a 3 é vazio */
    public static List<Shape> of(byte[] colors, int size) {
        boolean[] used = new boolean[colors.length];
        List<Shape> shapes = new ArrayList<>();
        for (int i = 0; i < colors.length; i++) {
            byte color = colors[i];
            if (used[i] || (color & 255) < 4) continue;
            int x = i % size;
            int y = i / size;
            int w = 1;
            while (x + w < size && colors[i + w] == color && !used[i + w]) w++;
            int h = 1;
            while (y + h < size && same(colors, used, i + h * size, w, color)) h++;
            for (int r = 0; r < h; r++) for (int c = 0; c < w; c++) used[i + r * size + c] = true;
            shapes.add(new Shape(x, y, w, h, color));
        }
        return shapes;
    }

    private static boolean same(byte[] colors, boolean[] used, int from, int w, byte color) {
        for (int k = from; k < from + w; k++) if (colors[k] != color || used[k]) return false;
        return true;
    }
}
