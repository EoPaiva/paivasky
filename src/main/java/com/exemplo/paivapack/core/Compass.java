package com.exemplo.paivapack.core;

/** Wishing Compass: dois usos, de lugares diferentes, apontam duas linhas; o destino é onde elas quase se cruzam. */
public final class Compass {
    public static final int PARTICLES = 25;
    /** Do primeiro para o segundo uso é preciso andar isto. */
    private static final double APART = 8;
    private static final double JUMP = 0.9;
    private static final double MISS = 5;

    private static final class Line {
        double[] from;
        double[] way = new double[3];
        double[] last;
        int count;
    }

    private Line first;
    private Line second;

    /** O jogador usou a bússola aqui. Devolve falso se está perto demais do primeiro uso. */
    public boolean use(double x, double y, double z) {
        Line line = new Line();
        line.from = line.last = new double[] {x, y, z};
        if (first == null || first.count < PARTICLES || second != null && second.count >= PARTICLES) {
            first = line;
            second = null;
            return true;
        }
        if (distance(first.from, line.from) < APART) return false;
        second = line;
        return true;
    }

    /** Uma partícula do rastro. Devolve o destino quando as duas linhas ficam prontas, ou nulo. */
    public double[] particle(double x, double y, double z) {
        Line line = second != null ? second : first;
        double[] at = {x, y, z};
        if (line == null || line.count >= PARTICLES || distance(line.last, at) > JUMP) return null;
        line.last = at;
        double far = distance(line.from, at);
        if (far == 0) return null;
        for (int i = 0; i < 3; i++) line.way[i] += (at[i] - line.from[i]) / far / PARTICLES;
        line.count++;
        return line == second && line.count == PARTICLES ? cross(first.from, first.way, second.from, second.way) : null;
    }

    /** Verdadeiro depois do primeiro uso: falta o segundo. */
    public boolean waiting() { return first != null && first.count >= PARTICLES && second == null; }

    public void reset() { first = second = null; }

    private static double[] cross(double[] p, double[] u, double[] q, double[] v) {
        double[] w = {p[0] - q[0], p[1] - q[1], p[2] - q[2]};
        double a = dot(u, u);
        double b = dot(u, v);
        double c = dot(v, v);
        double d = dot(u, w);
        double e = dot(v, w);
        double base = a * c - b * b;
        if (base < 1e-6) return null; // quase paralelas
        double s = (b * e - c * d) / base;
        double t = (a * e - b * d) / base;
        if (s < 0 || t < 0) return null;
        double[] one = new double[3];
        double[] two = new double[3];
        double[] middle = new double[3];
        for (int i = 0; i < 3; i++) {
            one[i] = p[i] + s * u[i];
            two[i] = q[i] + t * v[i];
            middle[i] = (one[i] + two[i]) / 2;
        }
        return distance(one, two) > MISS ? null : middle;
    }

    private static double dot(double[] a, double[] b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }

    private static double distance(double[] a, double[] b) { return Math.sqrt(Math.pow(a[0] - b[0], 2) + Math.pow(a[1] - b[1], 2) + Math.pow(a[2] - b[2], 2)); }
}
