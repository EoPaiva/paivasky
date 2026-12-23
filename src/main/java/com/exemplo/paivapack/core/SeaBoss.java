package com.exemplo.paivapack.core;

/** Um chefe do mar à vista: vida, há quanto tempo está vivo e quando não toma dano. */
public final class SeaBoss {
    /** Todo chefe nasce sem tomar dano por cinco segundos. */
    public static final long BORN = 5000;
    /** O Lord Jawbus sobe em dois segundos, espera os ajudantes e desce em dois. */
    private static final long MOVE = 2000;
    private static final int[] JAWBUS = {80, 60, 40, 20};
    public final String name;
    private final long born;
    private final boolean fresh;
    private double now;
    private double max;
    private int phase = 100;
    private long phaseAt = -1;
    private long clearAt = -1;
    private boolean helped;

    /** @param fresh nasceu agora, na frente do jogador; senão a hora de nascer não é conhecida */
    public SeaBoss(String name, long time, boolean fresh) {
        this.name = name;
        this.born = time;
        this.fresh = fresh;
    }

    /** @param helpers os ajudantes vivos ao lado dele */
    public void read(double health, double most, int helpers, long time) {
        now = health;
        max = Math.max(max, Math.max(health, most));
        if (!name.equals("Lord Jawbus") || max <= 0) return;
        int reached = 100;
        for (int step : JAWBUS) if (health * 100 / max <= step) reached = step;
        if (reached < phase) {
            phase = reached;
            phaseAt = time;
            clearAt = -1;
            helped = false;
        }
        if (phaseAt < 0) return;
        if (helpers > 0) {
            helped = true;
            clearAt = -1;
        } else if (helped && clearAt < 0) clearAt = Math.max(time, phaseAt + MOVE);
    }

    public double part() { return max <= 0 ? 0 : Math.clamp(now / max, 0, 1); }

    public double health() { return now; }

    public long alive(long time) { return time - born; }

    /** A hora de nascer é conhecida: o tempo de matar vale para o recorde. */
    public boolean timed() { return fresh; }

    /** Quanto falta para voltar a tomar dano; zero quando já toma e -1 quando depende dos ajudantes. */
    public long shielded(long time) {
        if (fresh && time - born < BORN) return born + BORN - time;
        if (phaseAt < 0) return 0;
        if (helped && clearAt < 0) return -1;
        long end = (clearAt < 0 ? phaseAt + MOVE : clearAt) + MOVE;
        return Math.max(0, end - time);
    }
}
