package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Quanto o jogador vai melhor ou pior com uma pessoa no grupo, contra as corridas do mesmo andar sem ela.
 *
 * @param runs  corridas com ela que entraram na conta
 * @param time  a diferença do tempo médio, em milissegundos; negativo é mais rápido
 * @param score a diferença da pontuação média
 */
public record Duo(String name, int runs, long time, double score) {
    /** Corridas de cada lado, com ela e sem ela, para um andar valer. */
    static final int ENOUGH = 3;

    /** Todos os que dá para comparar. Andares diferentes não se misturam: um F1 rápido não faz ninguém parecer melhor. */
    public static Map<String, Duo> all(List<RunLog.Run> runs, String me) {
        Map<String, List<RunLog.Run>> floors = new HashMap<>();
        Set<String> names = new HashSet<>();
        for (RunLog.Run r : runs) {
            if (r.team.size() < 2) continue; // sozinho, ou uma corrida antiga em que só ficou o próprio jogador
            floors.computeIfAbsent(r.floor, k -> new java.util.ArrayList<>()).add(r);
            for (TeamRun.Part p : r.team) if (!p.name.equals(me)) names.add(p.name);
        }
        Map<String, Duo> all = new HashMap<>();
        for (String name : names) {
            int count = 0;
            double time = 0;
            double score = 0;
            for (List<RunLog.Run> floor : floors.values()) {
                List<RunLog.Run> with = floor.stream().filter(r -> r.of(name) != null).toList();
                List<RunLog.Run> without = floor.stream().filter(r -> r.of(name) == null).toList();
                if (with.size() < ENOUGH || without.size() < ENOUGH) continue;
                count += with.size();
                time += with.size() * (time(with) - time(without));
                score += with.size() * (score(with) - score(without));
            }
            if (count > 0) all.put(name, new Duo(name, count, Math.round(time / count), score / count));
        }
        return all;
    }

    private static double time(List<RunLog.Run> runs) { return runs.stream().mapToLong(r -> r.time).average().orElse(0); }

    private static double score(List<RunLog.Run> runs) { return runs.stream().mapToInt(r -> r.score).average().orElse(0); }

    public boolean faster() { return time < 0; }

    /** "0:38 mais rápido". */
    public String timeText() { return Math.abs(time) < 1000 ? t("igual", "the same") : SkyTime.clock(Math.abs(time)) + (faster() ? t(" mais rápido", " faster") : t(" mais lento", " slower")); }

    /** "+6", "-3" ou "igual". */
    public String scoreText() {
        long whole = Math.round(score);
        return whole == 0 ? t("igual", "the same") : (whole > 0 ? "+" : "") + whole;
    }
}
