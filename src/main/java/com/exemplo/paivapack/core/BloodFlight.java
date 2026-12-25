package com.exemplo.paivapack.core;

/**
 * O voo de uma cabeça que o Watcher joga: para onde vai e quando o mob nasce. O tempo é em ticks do servidor, contado do primeiro
 * movimento. Distâncias e tempos do Odin (BSD-3-Clause) e do NoammAddons (GPL-3.0).
 */
public final class BloodFlight {
    private static final int FLIGHT = 38;
    /** Na primeira leva o Watcher joga devagar. */
    private static final int SLOW = 40;
    private static final double FAR = 11.9;
    private static final double FAR_FIRST = 16.1;
    /** Um salto maior que este é a cabeça sendo posta no lugar, não o voo. */
    private static final double LEAP = 3;
    private static final double STILL = 0.01;
    /** Com menos que isto a direção ainda treme. */
    private static final double AIM = 0.15;
    /** Parada por este tempo no meio do caminho: era só um ajuste. */
    private static final int STALL = 8;
    private static final int OVER = 10;
    /** Mais devagar que isto, por tick, ela só acompanha o Watcher. */
    private static final double DRIFT = 0.1;
    private static final int SURE = 6;

    private double[] from;
    private double[] last;
    private double[] to;
    private long started = -1;
    private long moved;
    private boolean first;

    public BloodFlight(double x, double y, double z) { from = last = new double[] {x, y, z}; }

    /** @param wave se ainda é a primeira leva */
    public void see(double x, double y, double z, long now, boolean wave) {
        double step = Math.hypot(x - last[0], z - last[2]);
        if (step < STILL) {
            if (started < 0) from = last = new double[] {x, y, z};
            else if (now - moved > STALL && Math.hypot(last[0] - from[0], last[2] - from[2]) < reach() / 2) rest();
            return;
        }
        double[] here = {x, y, z};
        // Vinha devagar, com o Watcher, e disparou: o voo começa agora
        if (started >= 0 && step >= AIM && Math.hypot(last[0] - from[0], last[2] - from[2]) / (moved - started + 1) < DRIFT) rest();
        if (started < 0) {
            if (step > LEAP) {
                from = last = here;
                return;
            }
            from = last;
            started = now;
            first = wave;
        }
        last = here;
        moved = now;
        if (now - started >= SURE && Math.hypot(x - from[0], z - from[2]) / (now - started) < DRIFT) {
            rest();
            return;
        }
        double[] way = {x - from[0], y - from[1], z - from[2]};
        double far = Math.sqrt(way[0] * way[0] + way[1] * way[1] + way[2] * way[2]);
        // Quanto mais ela anda, mais certa fica a direção
        if (far >= AIM) to = new double[] {from[0] + way[0] / far * reach(), from[1] + way[1] / far * reach(), from[2] + way[2] / far * reach()};
    }

    private void rest() {
        from = last;
        to = null;
        started = -1;
    }

    private double reach() { return first ? FAR_FIRST : FAR; }

    /** Onde o mob nasce, ou nulo enquanto a cabeça não voa. */
    public double[] to() { return to; }

    /** Quanto falta para nascer; negativo depois disso. */
    public long left(long now) { return FLIGHT + (first ? SLOW : 0) - (now - started); }

    /** Já nasceu: a mesma cabeça não vale de novo. */
    public boolean over(long now) { return started >= 0 && left(now) < -OVER; }
}
