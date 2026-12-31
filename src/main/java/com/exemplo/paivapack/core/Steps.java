package com.exemplo.paivapack.core;

import java.util.ArrayDeque;
import java.util.Deque;

/** Desfazer e refazer olhando só para como as coisas estão. Um arraste ou um giro da roda inteiro vira um passo só. */
public final class Steps<T> {
    private static final int MOST = 60;
    /** Quantas olhadas sem mudança encerram um gesto. */
    private static final int STILL = 5;

    private final Deque<T> past = new ArrayDeque<>();
    private final Deque<T> future = new ArrayDeque<>();
    private T last;
    private T seen;
    private int still;

    public Steps(T now) { last = seen = now; }

    /** @param busy o botão do mouse ainda está apertado */
    public void see(T now, boolean busy) {
        if (busy || !now.equals(seen)) {
            seen = now;
            still = 0;
        } else if (++still >= STILL) close(now);
    }

    /** O gesto acabou: o que mudou até aqui é um passo. */
    public void close(T now) {
        seen = now;
        if (now.equals(last)) return;
        past.push(last);
        if (past.size() > MOST) past.removeLast();
        future.clear();
        last = now;
    }

    /** @return como deve ficar, ou nulo se não há o que desfazer */
    public T undo(T now) { return turn(now, past, future); }

    public T redo(T now) { return turn(now, future, past); }

    private T turn(T now, Deque<T> from, Deque<T> to) {
        close(now);
        if (from.isEmpty()) return null;
        to.push(last);
        return seen = last = from.pop();
    }

    public boolean canUndo(T now) { return !past.isEmpty() || !now.equals(last); }

    public boolean canRedo() { return !future.isEmpty(); }
}
