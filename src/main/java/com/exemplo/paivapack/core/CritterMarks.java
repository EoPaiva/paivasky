package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.SafariList.Critter;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

/** Quais criaturas e recursos do Safari ganham marca. A conta do que rende segue o Sparkling Mutuals (LGPL-2.1). */
public final class CritterMarks {
    /** O que marcar. As que rendem são as dez com mais moedas por partida. */
    public static final int NEEDED = 0, NEEDED_AND_PAID = 1, PAID = 2, ALL = 3;
    /** A escolha para uma só: seguir o filtro, sempre ou nunca. */
    public static final int FILTER = 0, ALWAYS = 1, NEVER = 2;
    /** Os recursos, na ordem da tela. */
    public static final List<String> PLACES = List.of("nest", "wall", "mound", "floor");
    /** O que dá para pegar do chão, com a criatura para quem serve. O prêmio não serve para nenhuma. */
    public static final Map<String, List<String>> DROPS = drops();
    public static final String REWARD = "reward";

    private static Map<String, List<String>> drops() {
        Map<String, List<String>> all = new java.util.LinkedHashMap<>();
        for (String gem : List.of("Lime Gem", "Purple Gem", "Orange Gem")) all.put(gem, List.of("Gemzie"));
        for (String food : List.of("Wriggleworm", "Yogi Berry", "Bag of Seeds")) all.put(food, SafariList.BIRDS);
        all.put("Soothing Incense", List.of("Doomspiral"));
        all.put("Shining Coin", List.of("Gimmiegold"));
        all.put("Icebreaker", List.of("Troodon"));
        return java.util.Collections.unmodifiableMap(all);
    }

    /** A cor de fábrica de cada um: a do próprio item, em tom suave. */
    public static int dropColor(String name) {
        return switch (name) {
            case "Lime Gem", "Bag of Seeds" -> 0x9BE8BF;
            case "Purple Gem", "Soothing Incense" -> 0xD0A6FF;
            case "Orange Gem" -> 0xFFC08A;
            case "Wriggleworm" -> 0xFF9ECF;
            case "Yogi Berry" -> 0xFF8A8A;
            case "Shining Coin" -> 0xFEE15C;
            case "Icebreaker" -> 0x5FD0E6;
            default -> 0xC9B8FF;
        };
    }

    /** As cores que uma marca pode ter, além da dela. */
    public static final List<Integer> COLORS = List.of(0xFFFFFF, 0xFF8A8A, 0xFFC08A, 0xFEE15C, 0x9BE8BF, 0x5FD0E6, 0x8FB8FF, 0xD0A6FF, 0xFF9ECF);
    /** Quantos shards vêm por captura, em média, com uma sorte de caça comum. */
    private static final double SHARDS = 1.5025;
    private static final int BEST = 10;

    private CritterMarks() { }

    /** Um arquivo mexido à mão, ou de outra pessoa, não pode trazer escolhas que não existem. */
    static void fix(Config c) {
        c.critterWhich = Math.clamp(c.critterWhich, NEEDED, ALL);
        c.critterPaint = Math.clamp(c.critterPaint, 0, 1);
        if (c.critterShow == null) c.critterShow = new java.util.LinkedHashMap<>();
        c.critterShow.entrySet().removeIf(e -> !known(e.getKey()) || e.getValue() == null || e.getValue() != ALWAYS && e.getValue() != NEVER);
        if (c.critterColors == null) c.critterColors = new java.util.LinkedHashMap<>();
        c.critterColors.entrySet().removeIf(e -> !known(e.getKey()) || e.getValue() == null);
        c.critterColors.replaceAll((k, v) -> v & 0xFFFFFF);
    }

    private static boolean known(String name) { return name != null && (PLACES.contains(name) || DROPS.containsKey(name) || REWARD.equals(name) || SafariList.named(name) != null); }

    public static boolean shown(int own, int which, boolean needed, boolean paid) {
        if (own == ALWAYS) return true;
        if (own == NEVER) return false;
        return which == ALL || which != PAID && needed || (which == PAID || which == NEEDED_AND_PAID) && paid;
    }

    /** @param shard o preço de um shard, ou zero sem preço @param essence o de uma Safari Essence, ou zero */
    public static double run(Critter c, double shard, double essence) {
        return SafariStats.spawns(c.name()) * (SHARDS * shard + Math.max(0, essence) * 2 * ShardSale.essence(c.tier())); // capturar rende o dobro de reciclar o shard
    }

    /** As que mais rendem por partida. O Rockmite só aparece quebrando montes, e não entra. */
    public static List<String> best(ToDoubleFunction<String> shard, double essence) {
        Map<String, Double> coins = new HashMap<>();
        for (Critter c : SafariList.all()) {
            double price = shard.applyAsDouble(c.name());
            if (price > 0 && Double.isFinite(price) && !c.name().equals("Rockmite")) coins.put(c.name(), run(c, price, essence));
        }
        return coins.entrySet().stream().sorted(Map.Entry.<String, Double>comparingByValue(Comparator.reverseOrder()).thenComparing(Map.Entry.comparingByKey())).limit(BEST).map(Map.Entry::getKey).toList();
    }

    /** A próxima cor ao clicar: a dela, cada uma da lista, e a dela de novo. @return nulo para a dela */
    public static Integer next(Integer now) {
        int at = now == null ? -1 : COLORS.indexOf(now);
        return at + 1 < COLORS.size() ? COLORS.get(at + 1) : null;
    }
}
