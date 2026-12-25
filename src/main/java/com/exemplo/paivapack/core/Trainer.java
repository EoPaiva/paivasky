package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Olha as últimas corridas de um andar e diz onde o tempo e os pontos estão indo embora. */
public final class Trainer {
    /** @param usual o tempo do meio das últimas corridas: uma que deu errado não muda ele; @param best o melhor que o jogador já fez nesta parte */
    public record Part(String key, long usual, long best) {
        public long lost() { return usual - best; }
    }

    /**
     * @param parts da que mais perde tempo para a que menos perde
     * @param ideal o melhor de cada parte, tudo na mesma corrida
     * @param trend quanto as últimas demoraram a mais que as de antes; negativo é mais rápido, zero se não dá para comparar
     * @param skill quantos pontos se perdem em média, e assim para explore e speed
     * @param best300 em quantas de cada cem deu S+, ou -1 se nenhuma tem pontos
     * @param deaths quantas vezes o jogador morreu nelas; @param killer quem mais matou, ou ""
     */
    public record Report(int runs, List<Part> parts, long usual, long best, long ideal, long trend, double skill, double explore, double speed, int best300, int deaths, String killer) { }

    public static final int RECENT = 20;
    public static final int ENOUGH = 3;
    /** Com menos que isto de cada lado, a comparação é sorte. */
    private static final int HALF = 3;
    private static final int FULL = 100;
    private static final int TOP = 300;

    private Trainer() { }

    /** @param all as corridas de um andar, da mais antiga à mais nova. Nulo se ainda são poucas. */
    public static Report read(List<RunLog.Run> all, String me) {
        if (all.size() < ENOUGH) return null;
        List<RunLog.Run> last = all.subList(Math.max(0, all.size() - RECENT), all.size());
        List<Part> parts = new ArrayList<>();
        long sum = 0;
        for (String key : last.stream().flatMap(r -> r.parts.keySet().stream()).distinct().toList()) {
            long best = all.stream().filter(r -> r.parts.containsKey(key)).mapToLong(r -> r.parts.get(key)).min().orElse(0);
            parts.add(new Part(key, middle(last.stream().filter(r -> r.parts.containsKey(key)).mapToLong(r -> r.parts.get(key)).toArray()), best));
            sum += best;
        }
        parts.sort(Comparator.comparingLong(Part::lost).reversed());
        long outside = middle(last.stream().mapToLong(r -> Math.max(0, r.time - r.parts.values().stream().mapToLong(p -> p).sum())).toArray());
        long best = all.stream().mapToLong(r -> r.time).min().orElse(0);
        List<RunLog.Run> scored = last.stream().filter(r -> r.score > 0).toList();
        int deaths = 0;
        Map<String, Integer> by = new HashMap<>();
        for (RunLog.Run r : last) {
            for (RunLog.Fall f : r.falls) {
                if (!me.equals(f.who())) continue;
                deaths++;
                if (!f.by().isEmpty()) by.merge(f.by(), 1, Integer::sum);
            }
        }
        String killer = by.entrySet().stream().max(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry.comparingByKey())).map(Map.Entry::getKey).orElse("");
        return new Report(last.size(), parts, time(last), best, parts.isEmpty() ? best : Math.min(best, sum + outside), trend(last),
                scored.stream().mapToInt(r -> FULL - r.skill).average().orElse(0), scored.stream().mapToInt(r -> FULL - r.explore).average().orElse(0),
                scored.stream().mapToInt(r -> FULL - r.speed).average().orElse(0),
                scored.isEmpty() ? -1 : Math.round(100F * scored.stream().filter(r -> r.score >= TOP).count() / scored.size()), deaths, killer);
    }

    private static long trend(List<RunLog.Run> last) {
        int half = last.size() / 2;
        return half < HALF ? 0 : time(last.subList(last.size() - half, last.size())) - time(last.subList(0, half));
    }

    private static long time(List<RunLog.Run> runs) { return middle(runs.stream().mapToLong(r -> r.time).toArray()); }

    private static long middle(long[] times) {
        if (times.length == 0) return 0;
        java.util.Arrays.sort(times);
        int half = times.length / 2;
        return times.length % 2 == 1 ? times[half] : (times[half - 1] + times[half]) / 2;
    }
}
