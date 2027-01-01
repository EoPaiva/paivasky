package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Quantas criaturas do mar vivas são do próprio jogador: com dez, o jogo só dá peixe e tesouro até uma morrer. As dos outros não contam.
 * O jogo diz no chat o que você fisgou, e a criatura com esse nome que nasce junto da boia é a sua.
 */
public final class SeaCap {
    public static final int LIMIT = 10;
    /** O chat e a criatura não chegam no mesmo instante. */
    private static final long TOGETHER = 1500;
    private static final double REACH = 5;
    private static final double TALL = 9;
    /** Perto daqui, o que sumiu morreu; mais longe, pode só ter saído de vista. */
    private static final double SIGHT = 24;
    private static final long GONE = 400;
    private static final long RETURN = 5000;
    /** Depois disso o jogo tira a criatura sozinho. */
    private static final long LIFE = 360_000;
    private static final long AGAIN = 5000;
    /** Ao morrer viram outras, e para o limite continuam sendo uma só. */
    private static final Map<String, String> SPLITS = Map.of("Magma Slug", "Baby Magma Slug", "Water Hydra", "Water Hydra");

    private static final class Body {
        final int id;
        final String name;
        final long first;
        double x, y, z;
        long seen;
        /** Sumiu com o jogador longe dela. */
        boolean far;
        /** Desde quando ele está perto de novo; zero enquanto não voltou. */
        long back;

        Body(int id, String name, long now) {
            this.id = id;
            this.name = name;
            first = now;
        }
    }

    private static final class Own {
        final List<Body> bodies = new ArrayList<>();
        final long born;
        /** O nome em que ela se divide, ou nulo se já se dividiu. */
        String splits;
        long split;
        double x, y, z;

        Own(Body b) {
            bodies.add(b);
            born = b.first;
            splits = SPLITS.get(b.name);
        }
    }

    private final Map<Integer, Body> bodies = new HashMap<>();
    private final Set<Integer> taken = new HashSet<>();
    private final List<Own> own = new ArrayList<>();
    private String waiting;
    private int left;
    private long at;
    private double x, y, z;
    private boolean over;
    private long rang;

    /** Um nome que não está na lista de criaturas, mas é o pedaço de uma. */
    public static boolean piece(String name) { return SPLITS.containsValue(name); }

    /** O chat disse que esta é sua. @param count duas em um Double Hook */
    public void caught(String name, int count, double x, double y, double z, long now) {
        waiting = name;
        left = count;
        at = now;
        this.x = x;
        this.y = y;
        this.z = z;
        match(now);
    }

    /** Uma criatura à vista nesta passada, com o nome dela. */
    public void look(int id, String name, double x, double y, double z, long now) {
        Body b = bodies.get(id);
        if (b == null || !b.name.equals(name)) bodies.put(id, b = new Body(id, name, now));
        b.x = x;
        b.y = y;
        b.z = z;
        b.seen = now;
        b.far = false;
        b.back = 0;
    }

    /** Fim da passada, com o lugar do jogador. */
    public void end(double px, double py, double pz, long now) {
        match(now);
        for (Iterator<Own> all = own.iterator(); all.hasNext();) {
            Own o = all.next();
            o.bodies.removeIf(b -> dead(b, px, py, pz, now));
            if (o.bodies.isEmpty() && o.splits != null) {
                if (o.split == 0) o.split = now;
                for (Body b : bodies.values()) {
                    if (taken.contains(b.id) || !b.name.equals(o.splits) || o.split - b.first > TOGETHER || away(b, o.x, o.y, o.z) > REACH) continue;
                    o.bodies.add(b);
                    taken.add(b.id);
                }
                if (!o.bodies.isEmpty()) o.splits = null;
                else if (now - o.split <= TOGETHER) continue;
            }
            if (o.bodies.isEmpty() || now - o.born > LIFE) all.remove();
            else {
                Body b = o.bodies.getFirst();
                o.x = b.x;
                o.y = b.y;
                o.z = b.z;
            }
        }
        bodies.values().removeIf(b -> now - b.seen > GONE && !taken.contains(b.id) || now - b.first > LIFE && b.seen < now);
        taken.retainAll(bodies.keySet());
    }

    private static boolean dead(Body b, double px, double py, double pz, long now) {
        if (b.seen >= now) return false;
        // Sumiu longe: só depois de um tempo de volta ao lugar dá para dizer que ela não está mais lá
        if (away(b, px, py, pz) > SIGHT) {
            b.far = true;
            b.back = 0;
            return false;
        }
        if (!b.far) return now - b.seen > GONE;
        if (b.back == 0) b.back = now;
        return now - b.back > RETURN;
    }

    private static double away(Body b, double x, double y, double z) { return Math.sqrt((b.x - x) * (b.x - x) + (b.y - y) * (b.y - y) + (b.z - z) * (b.z - z)); }

    private void match(long now) {
        if (left > 0 && now - at > TOGETHER) left = 0;
        while (left > 0) {
            Body best = null;
            double least = REACH;
            for (Body b : bodies.values()) {
                if (taken.contains(b.id) || !b.name.equals(waiting) || Math.abs(b.first - at) > TOGETHER || Math.abs(b.y - y) > TALL) continue;
                double d = Math.hypot(b.x - x, b.z - z);
                if (d > least) continue;
                least = d;
                best = b;
            }
            if (best == null) return;
            taken.add(best.id);
            own.add(new Own(best));
            left--;
        }
    }

    public int count() { return own.size(); }

    /** @return se é a hora de apitar: uma vez ao chegar no número, e de novo de tempos em tempos se for para insistir */
    public boolean rings(int from, boolean insist, long now) {
        boolean was = over;
        over = count() >= from;
        if (!over || was && !(insist && now - rang >= AGAIN)) return false;
        rang = now;
        return true;
    }

    public void clear() {
        bodies.clear();
        taken.clear();
        own.clear();
        left = 0;
        over = false;
    }
}
