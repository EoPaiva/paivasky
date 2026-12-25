package com.exemplo.paivapack.core;

import com.google.gson.Gson;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Que encantamentos cada tipo de item aceita, do NotEnoughUpdates-REPO (MIT), e até que nível cada um vai, do SkyHanni-REPO (MIT). */
public final class Enchants {
    private record Data(Map<String, List<String>> items, List<List<String>> pools) { }

    /** Onde um nível está: no maior que existe, a um passo dele, ou mais baixo. */
    public enum Grade { MAX, NEAR, LOW }

    /** Levar um encantamento de um nível a outro. @param from zero se o item não tem  @param coins zero se o livro não está à venda */
    public record Step(String id, int from, int to, double coins) { }

    /** @param grows sobe usando o item, não com livros */
    private record Top(String name, int level, boolean grows) { }

    private static Data data;
    private static Map<String, Top> tops;
    private static Map<String, String> books;

    private Enchants() { }

    private static Data data() {
        if (data == null) {
            try (var in = new InputStreamReader(Enchants.class.getResourceAsStream("/assets/paivapack/dados/encantamentos.json"), StandardCharsets.UTF_8)) {
                data = new Gson().fromJson(in, Data.class);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return data;
    }

    /**
     * O que ainda cabe no item. De cada grupo que não combina entre si entra só um, e nenhum se já há um deles.
     * @param type a última linha da descrição sem a raridade, como "SWORD"
     */
    public static List<String> missing(String type, Set<String> has) {
        List<String> all = data().items.get(type.replace("DUNGEON ", ""));
        if (all == null || has.isEmpty()) return List.of();
        boolean ultimate = has.stream().anyMatch(h -> h.startsWith("ultimate_"));
        List<String> missing = new ArrayList<>();
        for (String name : all) {
            String id = name.toLowerCase(Locale.ROOT);
            if (has.contains(id) || id.startsWith("ultimate_")) continue;
            boolean taken = false;
            for (List<String> pool : data().pools) {
                if (!pool.contains(name)) continue;
                for (String other : pool) taken |= !other.equals(name) && (has.contains(other.toLowerCase(Locale.ROOT)) || missing.contains(other.toLowerCase(Locale.ROOT)));
            }
            if (!taken) missing.add(id);
        }
        if (!ultimate && all.stream().anyMatch(n -> n.startsWith("ultimate_"))) missing.add("ultimate");
        return missing;
    }

    private static Top top(String id, Prices prices) {
        if (tops == null) {
            Map<String, Top> all = new HashMap<>();
            try (var in = new BufferedReader(new InputStreamReader(Enchants.class.getResourceAsStream("/assets/paivapack/dados/niveis.txt"), StandardCharsets.UTF_8))) {
                for (String line; (line = in.readLine()) != null; ) {
                    String[] cell = line.split("\t", -1);
                    all.put(cell[0].toLowerCase(Locale.ROOT), new Top(cell[1], Integer.parseInt(cell[2]), cell[3].equals("S")));
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            tops = all;
        }
        Top known = tops.get(id.toLowerCase(Locale.ROOT));
        return known != null ? known : new Top(ItemNames.enchant(id), prices == null ? 0 : prices.highest(id), false); // um encantamento novo: o maior livro do Bazar
    }

    /** O livro de "Sharpness V" na lista de preços, ou nulo se o texto não é de um encantamento. */
    static String book(String text, Prices prices) {
        int space = text.lastIndexOf(' ');
        int level = space < 1 ? 0 : Roman.last(text);
        if (level == 0) return null;
        if (books == null) {
            top("sharpness", null);
            Map<String, String> all = new HashMap<>();
            tops.forEach((id, top) -> all.put(letters(top.name), id));
            books = all;
        }
        String name = text.substring(0, space);
        String id = books.getOrDefault(letters(name), name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_"));
        String key = "ENCHANTMENT_" + id.toUpperCase(Locale.ROOT) + "_" + level;
        return prices.buy(key) > 0 || id.startsWith("ultimate_") ? key : "ENCHANTMENT_ULTIMATE_" + id.toUpperCase(Locale.ROOT) + "_" + level;
    }

    /** O jogo ora escreve "Ultimate Wise", ora só "Wise". */
    private static String letters(String name) { return name.toLowerCase(Locale.ROOT).replaceFirst("^ultimate ", "").replaceAll("[^a-z0-9]", ""); }

    /** Como o jogo escreve: o id de "Dragon Tracer" é "aiming". */
    public static String name(String id) { return top(id, null).name; }

    public static Grade grade(String id, int level, Prices prices) {
        int top = top(id, prices).level;
        return top == 0 || level < top - 1 ? Grade.LOW : level >= top ? Grade.MAX : Grade.NEAR;
    }

    /** O que o item já tem e ainda sobe com livros, do mais barato para o mais caro. */
    public static List<Step> raise(Map<String, Integer> has, Prices prices) {
        List<Step> steps = new ArrayList<>();
        has.forEach((id, level) -> {
            Top top = top(id, prices);
            if (level < top.level && !top.grows) steps.add(step(id, level, top.level, prices));
        });
        return sorted(steps);
    }

    /** O que ainda cabe no item, no maior nível, do mais barato para o mais caro. */
    public static List<Step> lacking(String type, Map<String, Integer> has, Prices prices) {
        List<Step> steps = new ArrayList<>();
        for (String id : missing(type, has.keySet())) {
            Top top = top(id, prices);
            steps.add(step(id, 0, top.grows ? 1 : top.level, prices));
        }
        return sorted(steps);
    }

    private static Step step(String id, int from, int to, Prices prices) {
        return new Step(id, from, to, prices == null || to == 0 ? 0 : prices.buy("ENCHANTMENT_" + id.toUpperCase(Locale.ROOT) + "_" + to));
    }

    /** Os que não estão à venda ficam no fim. */
    private static List<Step> sorted(List<Step> steps) {
        steps.sort(Comparator.comparingDouble((Step s) -> s.coins > 0 ? s.coins : Double.MAX_VALUE).thenComparing(Step::id));
        return steps;
    }
}
