package com.exemplo.paivapack.core;

import java.util.ArrayDeque;
import java.util.Deque;

/** Quão rápido o servidor está andando, pelos avisos de hora que ele já manda uma vez por segundo. */
public final class Tps {
    private static final int KEEP = 15;
    private final Deque<long[]> marks = new ArrayDeque<>();
    private long last = -1;

    public void time(long gameTime, long now) {
        if (!marks.isEmpty() && (gameTime < marks.peekLast()[0] || now - marks.peekLast()[1] > 60_000)) marks.clear();
        marks.addLast(new long[] {gameTime, now});
        if (marks.size() > KEEP) marks.removeFirst();
        last = now;
    }

    /** De 0 a 20, ou -1 enquanto não dá para saber. */
    public double value() {
        if (marks.size() < 4) return -1;
        long[] a = marks.peekFirst();
        long[] b = marks.peekLast();
        return b[1] <= a[1] ? -1 : Math.min(20, (b[0] - a[0]) * 1000.0 / (b[1] - a[1]));
    }

    /** Há quanto tempo o servidor não fala, descontado o segundo normal. */
    public long silent(long now) { return last < 0 ? 0 : Math.max(0, now - last - 1200); }

    public void clear() {
        marks.clear();
        last = -1;
    }
}
