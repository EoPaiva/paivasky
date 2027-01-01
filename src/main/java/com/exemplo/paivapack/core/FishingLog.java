package com.exemplo.paivapack.core;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** As criaturas fisgadas desde que o jogo abriu. */
public final class FishingLog {
    private static final Pattern DOUBLE = Pattern.compile("(?:It's a )?Double Hook!(?: Woot woot!)?");
    private final Map<String, Integer> counts = new HashMap<>();
    private final Rate rate = new Rate(300_000);
    private boolean doubled;
    private int hooks;
    private int pairs;
    private int sinceRare;
    private String lastRare;

    /** Se o jogo disse que a próxima fisgada traz duas. */
    public static boolean isDouble(String text) { return DOUBLE.matcher(text.strip()).matches(); }

    /** @return a criatura desta mensagem, ou nulo */
    public SeaCreatures.Creature message(String text, long now, SeaCreatures all) {
        if (isDouble(text)) {
            doubled = true;
            return null;
        }
        SeaCreatures.Creature c = all.fromChat(text);
        if (c == null) return null;
        int amount = doubled ? 2 : 1;
        hooks++;
        if (doubled) pairs++;
        doubled = false;
        counts.merge(c.name(), amount, Integer::sum);
        rate.add(amount, now);
        if (c.rare()) {
            sinceRare = 0;
            lastRare = c.name();
        } else {
            sinceRare += amount;
        }
        return c;
    }

    public int total() { return (int) rate.total(); }

    /** O jogador quer contar de novo. */
    public void clear() {
        counts.clear();
        rate.clear();
        doubled = false;
        hooks = pairs = sinceRare = 0;
        lastRare = null;
    }

    /** Que parte das fisgadas trouxe duas, de 0 a 1. */
    public double doubles() { return hooks == 0 ? 0 : (double) pairs / hooks; }

    public Rate rate() { return rate; }

    public int sinceRare() { return sinceRare; }

    public String lastRare() { return lastRare; }

    public Map<String, Integer> counts() { return counts; }

    public List<Map.Entry<String, Integer>> top(int max) {
        return counts.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()
                .thenComparing(Map.Entry.comparingByKey())).limit(max).toList();
    }
}
