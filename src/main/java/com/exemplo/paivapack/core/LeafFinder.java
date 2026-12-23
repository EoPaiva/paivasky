package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;

/** Acha o Phantomleaf pelas distâncias que o som dele revela em lugares diferentes. */
public final class LeafFinder {
    private static final double NEAR = 1.5;
    private static final int MAX = 8;
    private static final double GOOD = 2;

    private record Ring(double x, double z, double far) { }

    private final List<Ring> rings = new ArrayList<>();

    /** @return se entrou uma medida nova */
    public boolean hear(double x, double z, double far) {
        for (Ring r : rings) if (Math.hypot(r.x - x, r.z - z) < NEAR) return false;
        if (rings.size() == MAX) rings.removeFirst();
        rings.add(new Ring(x, z, far));
        return true;
    }

    public int heard() { return rings.size(); }

    public void reset() { rings.clear(); }

    /** @return os lugares possíveis {x, z}: dois com duas medidas, um com três ou mais */
    public List<double[]> spots() {
        List<double[]> all = new ArrayList<>();
        if (rings.size() < 2) return all;
        Ring a = rings.getLast();
        for (int i = rings.size() - 2; i >= 0 && all.isEmpty(); i--) all.addAll(cross(a, rings.get(i)));
        if (rings.size() < 3 || all.size() < 2) return all;
        double first = off(all.get(0));
        double second = off(all.get(1));
        double[] best = all.get(first <= second ? 0 : 1);
        return Math.min(first, second) / rings.size() < GOOD ? List.of(best) : List.of();
    }

    private double off(double[] p) {
        double sum = 0;
        for (Ring r : rings) sum += Math.abs(Math.hypot(r.x - p[0], r.z - p[1]) - r.far);
        return sum;
    }

    private static List<double[]> cross(Ring a, Ring b) {
        double dx = b.x - a.x;
        double dz = b.z - a.z;
        double d = Math.hypot(dx, dz);
        double along = (a.far * a.far - b.far * b.far + d * d) / (2 * d);
        double side = a.far * a.far - along * along;
        if (side < -4) return List.of();
        side = Math.sqrt(Math.max(0, side));
        double x = a.x + along * dx / d;
        double z = a.z + along * dz / d;
        if (side < 1) return List.of(new double[] {x, z});
        return List.of(new double[] {x - side * dz / d, z + side * dx / d}, new double[] {x + side * dz / d, z - side * dx / d});
    }
}
