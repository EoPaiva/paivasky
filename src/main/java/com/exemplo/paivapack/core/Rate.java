package com.exemplo.paivapack.core;

/** Soma e média por hora. O relógio para quando o jogador fica um tempo sem ganhar nada. */
public final class Rate {
    private final long idle;
    private double total;
    private long active;
    private long last = -1;

    public Rate(long idle) { this.idle = idle; }

    public void add(double amount, long now) {
        if (last >= 0) active += Math.min(now - last, idle);
        last = now;
        total += amount;
    }

    public void clear() {
        total = active = 0;
        last = -1;
    }

    public double total() { return total; }

    public long time(long now) { return last < 0 ? 0 : active + Math.min(now - last, idle); }

    public boolean idle(long now) { return last < 0 || now - last >= idle; }

    /** O ritmo, só depois de um minuto: antes disso o número é alto demais para acreditar. */
    public double steady(long now) { return time(now) < 60_000 ? 0 : perHour(now); }

    public double perHour(long now) {
        long time = time(now);
        return time <= 0 ? 0 : total * 3_600_000 / time;
    }
}
