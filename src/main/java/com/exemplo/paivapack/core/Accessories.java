package com.exemplo.paivapack.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToDoubleFunction;

/** Os acessórios que faltam, do poder mágico mais barato ao mais caro, e as metas do medidor de slayer. */
public final class Accessories {
    /** @param power quanto de poder mágico ele acrescenta */
    public record Missing(String id, String name, double price, int power) {
        public double each() { return price / power; }
    }

    private static final Map<String, Set<String>> UPGRADES = new HashMap<>();
    private static final List<String> LADDER = List.of("TALISMAN", "RING", "ARTIFACT", "RELIC", "HEIRLOOM");
    private static final Set<String> IGNORED = new HashSet<>();
    private static final Map<String, Map<String, Long>> METERS = new HashMap<>();

    static {
        try (var in = new BufferedReader(new InputStreamReader(Accessories.class.getResourceAsStream("/assets/paivapack/dados/acessorios.txt"), StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null; ) {
                String rest = line.substring(2);
                if (line.startsWith("I ")) IGNORED.addAll(List.of(rest.split(" ")));
                if (line.startsWith("U ")) {
                    String[] ids = rest.split(" ");
                    UPGRADES.put(ids[0], Set.of(ids).stream().filter(i -> !i.equals(ids[0])).collect(java.util.stream.Collectors.toSet()));
                }
                if (line.startsWith("S ")) {
                    Map<String, Long> goals = new HashMap<>();
                    for (String pair : rest.substring(rest.indexOf('|') + 1).split(" ")) goals.put(pair.substring(0, pair.indexOf('=')), Digits.large(pair.substring(pair.indexOf('=') + 1)));
                    METERS.put(rest.substring(0, rest.indexOf('|')), goals);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Accessories() { }

    public static int power(String tier) {
        return switch (tier) {
            case "UNCOMMON" -> 5;
            case "RARE" -> 8;
            case "EPIC" -> 12;
            case "LEGENDARY" -> 16;
            case "MYTHIC" -> 22;
            default -> 3;
        };
    }

    /** @param owned os códigos do que o jogador tem na bolsa */
    public static List<Missing> missing(Set<String> owned, Collection<Catalog.Entry> all, ToDoubleFunction<String> price) {
        List<Missing> missing = new ArrayList<>();
        for (Catalog.Entry e : all) {
            if (!e.category().equals("ACCESSORY") || IGNORED.contains(e.id()) || owned.contains(e.id())) continue;
            if (owned.stream().anyMatch(o -> above(e.id(), o))) continue;
            double cost = price.applyAsDouble(e.id());
            if (cost <= 0) continue; // sem preço, não dá para comparar
            // O que já se tem da mesma família deixa de contar
            int before = 0;
            for (String o : owned) if (above(o, e.id())) before = Math.max(before, tier(o, all));
            int gain = power(e.tier()) - before;
            if (gain > 0) missing.add(new Missing(e.id(), e.name(), cost, gain));
        }
        missing.sort(Comparator.comparingDouble(Missing::each));
        // De cada família fica só o melhor negócio
        List<Missing> best = new ArrayList<>();
        for (Missing m : missing) if (best.stream().noneMatch(b -> family(b.id, m.id))) best.add(m);
        return best;
    }

    /** Os que faltam, não se vendem e vêm de uma receita: de cada família, o próximo passo. @param priced os que já estão na lista de compras */
    public static List<Missing> crafts(Set<String> owned, Collection<Catalog.Entry> all, ToDoubleFunction<String> price, List<Missing> priced) {
        List<Missing> found = new ArrayList<>();
        for (Catalog.Entry e : all) {
            if (!e.crafted() || !e.category().equals("ACCESSORY") || IGNORED.contains(e.id()) || owned.contains(e.id()) || price.applyAsDouble(e.id()) > 0) continue;
            if (owned.stream().anyMatch(o -> above(e.id(), o)) || priced.stream().anyMatch(p -> family(p.id, e.id()))) continue;
            int before = 0;
            for (String o : owned) if (above(o, e.id())) before = Math.max(before, tier(o, all));
            if (power(e.tier()) > before) found.add(new Missing(e.id(), e.name(), 0, power(e.tier()) - before));
        }
        found.sort(Comparator.comparingInt(Missing::power).thenComparing(Missing::name));
        List<Missing> next = new ArrayList<>();
        for (Missing m : found) if (next.stream().noneMatch(n -> family(n.id, m.id))) next.add(m);
        return next;
    }

    private static int tier(String id, Collection<Catalog.Entry> all) {
        for (Catalog.Entry e : all) if (e.id().equals(id)) return power(e.tier());
        return 0;
    }

    /** @return se o segundo é uma versão melhor do primeiro; as famílias que a lista ainda não conhece saem do nome */
    private static boolean above(String id, String better) {
        if (UPGRADES.getOrDefault(id, Set.of()).contains(better)) return true;
        int cut = id.lastIndexOf('_') + 1;
        if (cut == 0 || !better.startsWith(id.substring(0, cut))) return false;
        String from = id.substring(cut);
        String to = better.substring(cut);
        if (from.matches("\\d{4}") && to.matches("\\d{4}")) return to.compareTo(from) > 0;
        return LADDER.contains(from) && LADDER.indexOf(to) > LADDER.indexOf(from);
    }

    static boolean family(String a, String b) { return above(a, b) || above(b, a); }

    /** Quanto XP o medidor pede para garantir o item, ou 0. @param key o código de preço */
    public static long goal(String slayer, String key) {
        if (key == null) return 0;
        for (var e : METERS.getOrDefault(slayer, Map.of()).entrySet()) {
            String id = e.getKey();
            int level = id.indexOf(';');
            if (id.equals(key) || level > 0 && key.endsWith(id.substring(0, level) + "_" + id.substring(level + 1))) return e.getValue();
        }
        return 0;
    }

    public static boolean slayer(String name) { return METERS.containsKey(name); }
}
