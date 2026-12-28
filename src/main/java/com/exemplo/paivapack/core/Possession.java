package com.exemplo.paivapack.core;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Em qual lobo o Sven de nível 5 entrou. Cada pista soma pontos, que caem a cada tick; o lobo só vale com pontos de sobra, para a marca não
 * pular de um para o outro. As pistas e os números são do WolfSlayerFeatures do SkyHanni (LGPL-2.1).
 */
public final class Possession {
    private static final double FADE = 0.9;
    private static final double ACTED = 10;
    private static final double SURE = 8;
    private static final double LEAST = 3;
    /** Quanto outro lobo precisa passar do atual para tomar o lugar. */
    private static final double AHEAD = 2;

    private final Map<Integer, Double> points = new HashMap<>();
    private final Set<Integer> acted = new HashSet<>();
    private final Set<Integer> out = new HashSet<>();
    private Integer now;

    public void clear() {
        points.clear();
        acted.clear();
        out.clear();
        now = null;
    }

    public void tick() { points.replaceAll((id, p) -> p * FADE); }

    public void clue(int id, double amount) { if (!out.contains(id)) points.merge(id, amount, Double::sum); }

    /** Fez algo que só o possuído faz. Conta uma vez. */
    public void acted(int id) { if (!out.contains(id) && acted.add(id)) clue(id, ACTED); }

    /** Fez algo que o possuído não faz. */
    public void not(int id) {
        out.add(id);
        points.remove(id);
    }

    public boolean ruledOut(int id) { return out.contains(id); }

    /** O lobo possuído, ou nulo sem certeza. @param able os que estão de pé */
    public Integer pick(Collection<Integer> able) {
        if (now != null && (!able.contains(now) || out.contains(now))) now = null;
        Integer best = null;
        for (int id : able) if (!out.contains(id) && score(id) > LEAST && (best == null || score(id) > score(best))) best = id;
        if (best != null && (now == null || best.equals(now) || score(best) >= score(now) + AHEAD)) now = best;
        return now != null && (acted.contains(now) || score(now) >= SURE) ? now : null;
    }

    private double score(int id) { return points.getOrDefault(id, 0.0); }
}
