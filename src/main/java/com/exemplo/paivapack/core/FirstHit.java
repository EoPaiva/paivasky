package com.exemplo.paivapack.core;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/** Quais bosses ainda não levaram o primeiro golpe do jogador. Cada um é conhecido pelo dono, porque alguns trocam de corpo no meio da luta. */
public final class FirstHit {
    /** Sem ver o boss desta pessoa por este tempo, o próximo é outro. */
    public static final long GONE = 10_000;

    private static final class Fight {
        int body;
        long seen;
        boolean begun;
    }

    private static final int LAST = 64;
    private final Map<String, Fight> fights = new HashMap<>();
    /** Os últimos mobs golpeados: um miniboss só passa a ser do jogador depois do golpe. */
    private final Deque<Integer> struck = new ArrayDeque<>();

    /** O boss desta pessoa está à vista agora. @return se ele ainda espera o primeiro golpe */
    public boolean waits(String owner, int body, long now) {
        Fight f = fights.get(owner);
        if (f == null || now - f.seen > GONE) {
            fights.put(owner, f = new Fight());
            f.begun = struck.contains(body);
        }
        f.body = body;
        f.seen = now;
        return !f.begun;
    }

    public void hit(int body, long now) {
        if (!struck.contains(body)) struck.add(body);
        if (struck.size() > LAST) struck.poll();
        for (Fight f : fights.values()) if (f.body == body && now - f.seen <= GONE) f.begun = true;
    }

    public void over(String owner) { fights.remove(owner); }

    public void clear() {
        fights.clear();
        struck.clear();
    }
}
