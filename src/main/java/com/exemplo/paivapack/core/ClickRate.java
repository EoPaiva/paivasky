package com.exemplo.paivapack.core;

/** Quantos cliques couberam no último segundo. */
public final class ClickRate {
    private static final long SECOND = 1000;
    /** Ninguém clica mais do que isto em um segundo. */
    private final long[] at = new long[64];
    private int next;

    public void click(long now) {
        at[next] = now;
        next = (next + 1) % at.length;
    }

    public int count(long now) {
        int n = 0;
        for (long t : at) if (t != 0 && now - t < SECOND) n++;
        return n;
    }
}
