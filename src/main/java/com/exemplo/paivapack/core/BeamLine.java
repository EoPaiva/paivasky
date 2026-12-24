package com.exemplo.paivapack.core;

/** Junta em uma linha as partículas que o tiro do mago solta, uma atrás da outra. */
public final class BeamLine {
    private static final double GAP = 0.8;
    private static final double STRAIGHT = 0.99;
    /** Menos que isto é um fogo de artifício qualquer. */
    private static final int ENOUGH = 6;

    public final double[] from;
    public double[] to;
    public final long at;
    private int points = 1;

    public BeamLine(double x, double y, double z, long now) {
        from = new double[] {x, y, z};
        to = from;
        at = now;
    }

    /** @return falso se este ponto é de outro tiro */
    public boolean add(double x, double y, double z) {
        double[] step = {x - to[0], y - to[1], z - to[2]};
        double far = length(step);
        if (far == 0) return true;
        if (far > GAP) return false;
        if (points > 1) {
            double[] way = {to[0] - from[0], to[1] - from[1], to[2] - from[2]};
            double same = (way[0] * step[0] + way[1] * step[1] + way[2] * step[2]) / length(way) / far;
            if (same < STRAIGHT) return false;
        }
        to = new double[] {x, y, z};
        points++;
        return true;
    }

    public boolean shown() { return points >= ENOUGH; }

    private static double length(double[] v) { return Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]); }
}
