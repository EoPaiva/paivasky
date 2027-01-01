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

    /** As que só se confere indo atrás, uma por uma; as outras aparecem só de passar por perto. */
    private static final java.util.Set<String> MANUAL = java.util.Set.of("Rockmite", "Snoozle", "Gemzie", "Honeybug", "Gazer", "Gimmiegold", "Doomspiral", "Wumpa", "Bluebird", "Parakeet", "Macaw");

    /** @param wanted o que o grupo ainda não tem, ou nulo sem saber @return com todas as fáceis de conferir junto */
    public static java.util.Set<String> scanned(java.util.Set<String> wanted) {
        java.util.Set<String> all = new java.util.HashSet<>(wanted == null ? java.util.Set.of() : wanted);
        for (Critter c : SafariList.all()) if (!MANUAL.contains(c.name())) all.add(c.name());
        return all;
    }

    /** A cor que cada criatura tem no Sparkling Mutuals: uma para cada, e não por raridade. */
    private static final Map<String, Integer> OWN = Map.ofEntries(Map.entry("Areita", 0x00F7FF), Map.entry("Billygoat", 0xFF0000), Map.entry("Bloodbat", 0xF31C12), Map.entry("Bluebird", 0x173AE8), Map.entry("Cavernfish", 0xF68929),
            Map.entry("Chuckwalla", 0xE3C0A2), Map.entry("Doomspiral", 0x00F0EF), Map.entry("Driftling", 0xFFEC5B), Map.entry("Duplico", 0xD7D7D7), Map.entry("Flitter", 0x55C0EB), Map.entry("Fluffling", 0x66DAFA),
            Map.entry("Foxtrot", 0xF26F14), Map.entry("Gazer", 0x07CFF3), Map.entry("Gemzie", 0x9132FF), Map.entry("Gimmiegold", 0xF3C900), Map.entry("Hideonfloor", 0x0095FF), Map.entry("Hideonwall", 0xFF00F2),
            Map.entry("Hideyho", 0xFFFFFF), Map.entry("Honeybug", 0xF0BE1E), Map.entry("Litterbug", 0xAB00FF), Map.entry("Macaw", 0xFFD200), Map.entry("Mantis Shrimp", 0xFF0000), Map.entry("Nozzlenose", 0xFF0000),
            Map.entry("Parakeet", 0x6BEE3B), Map.entry("Polaris", 0xFF0000), Map.entry("Rockmite", 0xD57E7B), Map.entry("Scrappy", 0xEA5577), Map.entry("Shuddersquid", 0xFF0000), Map.entry("Shyworm", 0x79F24C),
            Map.entry("Snoozle", 0xEB3B3B), Map.entry("Solsnatcher", 0xFF0000), Map.entry("Strongarm", 0xE47D15), Map.entry("Tepid", 0xFF0000), Map.entry("Treefrog", 0x39FF57), Map.entry("Troodon", 0xFF0000),
            Map.entry("Woodchucker", 0xF32F13), Map.entry("Wumpa", 0xFF0000));

    public static int own(String critter) { return OWN.getOrDefault(critter, 0xFFFFFF); }

    /** A cor de fábrica de cada um: a mesma do Sparkling Mutuals. */
    public static int dropColor(String name) {
        return switch (name) {
            case "Lime Gem", "Bag of Seeds", "Soothing Incense", "Icebreaker" -> 0x00FF00;
            case "Purple Gem" -> 0xB500FF;
            case "Orange Gem" -> 0xFFAE00;
            case "Wriggleworm" -> 0xFF2F00;
            case "Yogi Berry" -> 0x00C4FF;
            case "Shining Coin" -> 0xFFE900;
            default -> 0x6D6D75;
        };
    }

    /** A cor de fábrica de um lugar: ninho, parede ou monte. */
    public static int placeColor(String place) { return switch (place) { case "nest" -> 0x55FF55; case "wall" -> 0xFFAA00; case "mound" -> 0xFFFFFF; default -> 0x00FF00; }; }

    /** A cor do que um Scrappy come. */
    public static int foodColor(ScrappyFoods.Food food) { return switch (food) { case FISH -> 0xFF0000; case WHEAT -> 0xFFFF00; case LILY -> 0x00FF00; }; }

    /** A escolha que vale para quem não mexeu: o Hideyho e os prêmios do chão aparecem sempre. */
    public static int usual(String key) { return key.equals("Hideyho") || key.equals(REWARD) ? ALWAYS : FILTER; }

    public static int pick(Config c, String key) { return c.critterShow.getOrDefault(key, usual(key)); }

    /** Guarda uma escolha; a de fábrica não ocupa lugar no arquivo. */
    public static void choose(Config c, String key, int way) {
        if (way == usual(key)) c.critterShow.remove(key);
        else c.critterShow.put(key, way);
    }

    /** O prêmio e o Icebreaker só interessam a quem está no mesmo bioma deles. */
    public static boolean local(String drop) { return drop.equals(REWARD) || drop.equals("Icebreaker"); }

    /** As cores que uma marca pode ter, além da dela. */
    public static final List<Integer> COLORS = List.of(0xFFFFFF, 0xFF8A8A, 0xFFC08A, 0xFEE15C, 0x9BE8BF, 0x5FD0E6, 0x8FB8FF, 0xD0A6FF, 0xFF9ECF);
    /** Quantos shards vêm por captura, em média, com uma sorte de caça comum. */
    private static final double SHARDS = 1.5025;
    private static final int BEST = 10;

    private CritterMarks() { }

    /** Um arquivo mexido à mão, ou de outra pessoa, não pode trazer escolhas que não existem. */
    static void fix(Config c) {
        c.critterWhich = Math.clamp(c.critterWhich, NEEDED, ALL);
        c.critterPaint = Math.clamp(c.critterPaint, 0, 2);
        if (c.critterShow == null) c.critterShow = new java.util.LinkedHashMap<>();
        c.critterShow.entrySet().removeIf(e -> !known(e.getKey()) || e.getValue() == null || e.getValue() < FILTER || e.getValue() > NEVER || e.getValue() == usual(e.getKey()));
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
