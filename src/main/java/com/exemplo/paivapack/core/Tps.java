package com.exemplo.paivapack.core;

import java.util.ArrayDeque;
import java.util.Deque;

/** Quão rápido o servidor está andando, pelos avisos de hora que ele já manda uma vez por segundo. */
public final class Tps {
    private static final int KEEP = 15;
    private final Deque<long[]> marks = new ArrayDeque<>();
    private long last = -1;
    private long lastTick;
    /** De onde a conta do atraso começou: a hora do servidor e a de verdade. Nulo até o primeiro aviso depois de {@link #count}. */
    private long[] since;
    private boolean counting;

    public void time(long gameTime, long now) {
        if (!marks.isEmpty() && (gameTime < marks.peekLast()[0] || now - marks.peekLast()[1] > 60_000)) marks.clear();
        marks.addLast(new long[] {gameTime, now});
        if (marks.size() > KEEP) marks.removeFirst();
        last = now;
        if (since != null && gameTime < lastTick) counting = false; // outro mundo: a conta não vale mais
        if (counting && since == null) since = new long[] {gameTime, now};
        lastTick = gameTime;
    }

    /** Começa a contar quanto o servidor atrasa. */
    public void count() {
        counting = true;
        since = null;
    }

    /** Quanto tempo de verdade passou a mais do que o servidor contou, em ms. Zero se não dá para confiar na conta. */
    public long lost() {
        if (!counting || since == null) return 0;
        long real = last - since[1];
        long lost = real - (lastTick - since[0]) * 50;
        return lost <= 0 || lost > real / 2 ? 0 : lost;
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
        counting = false;
        since = null;
    }
}
