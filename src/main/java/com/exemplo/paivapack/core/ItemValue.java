package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToIntFunction;
import java.util.stream.Stream;

/** Quanto custaria montar um item igual: ele limpo mais tudo o que foi posto nele. */
public final class ItemValue {
    /** @param key o nome na lista de preços */
    public record Part(String key, double coins) { }

    static final String[] STARS = {"FIRST", "SECOND", "THIRD", "FOURTH", "FIFTH"};
    /** Quantas vezes o número guardado no item vale o produto. */
    private static final Map<String, String> COUNTED = Map.of("rarity_upgrades", "RECOMBOBULATOR_3000", "art_of_war_count", "THE_ART_OF_WAR",
            "artOfPeaceApplied", "THE_ART_OF_PEACE", "farming_for_dummies_count", "FARMING_FOR_DUMMIES", "ethermerge", "ETHERWARP_CONDUIT",
            "tuned_transmission", "TRANSMISSION_TUNER", "wood_singularity", "WOOD_SINGULARITY", "stats_book", "BOOK_OF_STATS",
            "polarvoid", "POLARVOID_BOOK", "jalapeno_count", "JALAPENO_BOOK");

    /** Encantamentos que sobem de nível com o uso: só o primeiro livro custa dinheiro. */
    private static final Set<String> GROWN = Set.of("champion", "expertise", "compact", "cultivating", "hecatomb", "toxophilite", "absorb");
    /** Nenhum encantamento que se consegue jogando passa daqui. */
    private static final int HIGHEST = 10;
    private static final List<String> NAMES = Stream.concat(COUNTED.keySet().stream(), Stream.of("hot_potato_count", "upgrade_level")).toList();

    private ItemValue() { }

    /** Os números guardados no item que mudam o preço dele. */
    public static List<String> counted() { return NAMES; }

    /**
     * @param base   o item limpo, na lista de preços
     * @param counts um número guardado no item; zero se não há
     * @param extras pergaminhos, gemas e outras peças, já com o nome da lista de preços
     */
    public static List<Part> parts(String base, ToIntFunction<String> counts, Map<String, Integer> enchants, List<String> extras, Prices prices) {
        if (base == null) return List.of(); // um botão de menu, ou um pet com os dados quebrados
        List<Part> parts = new ArrayList<>();
        parts.add(new Part(base, prices.buy(base)));
        COUNTED.forEach((name, key) -> {
            // Só conta que foi aplicado; "stats_book" guarda as mortes, não quantos livros
            int times = name.equals("stats_book") ? Math.min(1, counts.applyAsInt(name)) : counts.applyAsInt(name);
            add(parts, key, times, prices);
        });
        int potato = counts.applyAsInt("hot_potato_count");
        add(parts, "HOT_POTATO_BOOK", Math.min(potato, 10), prices);
        add(parts, "FUMING_POTATO_BOOK", potato - 10, prices);
        stars(parts, base, counts.applyAsInt("upgrade_level"), prices);
        enchants.forEach((name, level) -> parts.add(new Part(name, enchant(name, level, prices))));
        for (String key : extras) add(parts, key, 1, prices);
        parts.removeIf(p -> p.coins <= 0 && !p.key.equals(base));
        return parts;
    }

    /** O que cada estrela custou. Só o item de dungeon, que para na quinta, passa daí com Master Star; o da Crimson Isle tem dez próprias. */
    private static void stars(List<Part> parts, String base, int level, Prices prices) {
        List<Map<String, Integer>> own = Estimate.stars(base);
        Map<String, Integer> paid = new LinkedHashMap<>();
        for (Map<String, Integer> star : own.subList(0, Math.clamp(level, 0, own.size()))) star.forEach((key, n) -> paid.merge(key, n, Integer::sum));
        paid.forEach((key, n) -> {
            if (key.equals(Estimate.COIN)) parts.add(new Part(key, n));
            else add(parts, key, n, prices);
        });
        if (own.size() <= Estimate.DUNGEON_STARS) for (int i = 0; i < Math.min(STARS.length, level - Estimate.DUNGEON_STARS); i++) add(parts, STARS[i] + "_MASTER_STAR", 1, prices);
    }

    private static void add(List<Part> parts, String key, int times, Prices prices) {
        if (times > 0) parts.add(new Part(key, prices.buy(key) * times));
    }

    /** Dois livros iguais viram um do nível seguinte, então o que falta à venda se monta com os de baixo. */
    static double enchant(String name, int level, Prices prices) {
        if (level > HIGHEST) return 0; // só em itens de administrador
        String key = "ENCHANTMENT_" + name.toUpperCase(java.util.Locale.ROOT) + "_";
        for (int from = GROWN.contains(name) ? 1 : level; from >= 1; from--) {
            double price = prices.buy(key + from);
            if (price > 0) return GROWN.contains(name) ? price : price * (1L << (level - from));
        }
        return 0;
    }

    public static double sum(List<Part> parts) { return parts.stream().mapToDouble(Part::coins).sum(); }

    /** @param slots como o item guarda: o encaixe e a qualidade; encaixes livres dizem a pedra em outro campo, com "_gem" */
    public static List<String> gems(Map<String, String> slots) {
        List<String> keys = new ArrayList<>();
        slots.forEach((slot, quality) -> {
            if (slot.endsWith("_gem") || !quality.matches("[A-Z]+")) return;
            String gem = slots.getOrDefault(slot + "_gem", slot.replaceFirst("_\\d+$", ""));
            keys.add(quality + "_" + gem + "_GEM");
        });
        return keys;
    }
}
