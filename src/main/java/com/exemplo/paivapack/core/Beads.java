package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;

/** Pontos a distâncias iguais por uma linha de vários pedaços. */
public final class Beads {
    private Beads() { }

    /** @param first a que distância do começo fica o primeiro; os outros vêm de {@code gap} em {@code gap}, no máximo {@code most} */
    public static List<double[]> along(List<double[]> points, double first, double gap, int most) {
        List<double[]> out = new ArrayList<>();
        double next = first;
        double done = 0;
        for (int i = 1; i < points.size() && out.size() < most; i++) {
            double[] a = points.get(i - 1);
            double[] b = points.get(i);
            double length = Math.sqrt((b[0] - a[0]) * (b[0] - a[0]) + (b[1] - a[1]) * (b[1] - a[1]) + (b[2] - a[2]) * (b[2] - a[2]));
            for (; next <= done + length && length > 0 && out.size() < most; next += gap) {
                double part = (next - done) / length;
                out.add(new double[] {a[0] + (b[0] - a[0]) * part, a[1] + (b[1] - a[1]) * part, a[2] + (b[2] - a[2]) * part});
            }
            done += length;
        }
        return out;
    }
}
