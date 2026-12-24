package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.ItemValue.Part;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Quanto vale tudo o que um jogador tem, com os mesmos preços que o mod mostra nos itens. O servidor só diz o que existe; a conta é feita aqui.
 *
 * @param coins  bolsa e bancos
 * @param looks  quanto se pede pelos cosméticos; fica fora da soma, porque quase nenhuma é vendida por esse preço
 * @param bound  a parte que está presa ao jogador e não dá para vender
 * @param places a soma de cada lugar, do maior para o menor
 * @param things cada item com valor, do mais caro para o mais barato
 */
public record Wealth(double coins, double looks, double bound, Map<String, Double> places, List<Thing> things) {
    /** @param tier a raridade, só para pets; vazio no resto */
    public record Thing(String name, String place, String tier, double coins, boolean bound, List<Part> parts) { }

    private static final String SKIN = "PET_SKIN_";
    private static final int TOP = 100;
    private static final int STEPS = 99;

    public double items() { return places.values().stream().mapToDouble(Double::doubleValue).sum(); }

    public double all() { return coins + items(); }

    /** @return nulo enquanto os preços não chegam ou quando os inventários vieram fechados */
    public static Wealth of(Tree m, Prices prices) {
        if (prices == null || !m.at("goods").exists()) return null;
        List<Thing> all = new ArrayList<>();
        double looks = 0;
        for (Tree g : m.list("goods")) {
            if (g.yes("z")) looks += Math.max(1, g.number("n")) * prices.buy(g.text("k"));
            else add(all, thing(g, prices));
        }
        for (Tree p : m.list("pets")) {
            add(all, pet(p, prices));
            if (!p.text("skin").isEmpty()) looks += prices.buy(SKIN + p.text("skin"));
        }
        m.children("sacks").forEach((id, n) -> add(all, new Thing(ItemNames.item(id), "sacks", "", n.number() * prices.of(id), false, List.of())));
        m.children("stats.miscStats.essence").forEach((kind, n) -> add(all, new Thing(ItemNames.of(kind) + " Essence", "essence", "",
                n.number() * prices.of("ESSENCE_" + kind.toUpperCase(Locale.ROOT)), false, List.of())));
        all.sort(Comparator.comparingDouble(Thing::coins).reversed());
        Map<String, Double> sums = new HashMap<>();
        double bound = 0;
        for (Thing t : all) {
            sums.merge(group(t.place), t.coins, Double::sum);
            if (t.bound) bound += t.coins;
        }
        Map<String, Double> places = new LinkedHashMap<>();
        sums.entrySet().stream().sorted((a, b) -> Double.compare(b.getValue(), a.getValue())).forEach(e -> places.put(e.getKey(), e.getValue()));
        return new Wealth(m.number("purse") + m.number("bankBalance") + m.number("personalBank"), looks, bound, places, List.copyOf(all.subList(0, Math.min(TOP, all.size()))));
    }

    private static void add(List<Thing> all, Thing t) { if (t.coins > 0) all.add(t); }

    /** Os inventários numerados contam juntos. */
    private static String group(String place) { return place.startsWith("backpack_") ? "backpacks" : place; }

    static ItemTag tag(Tree g) {
        return new ItemTag(g.text("k"), whole(g.children("c")), whole(g.children("e")), g.list("x").stream().map(Tree::text).toList());
    }

    private static Map<String, Integer> whole(Map<String, Tree> from) {
        Map<String, Integer> all = new HashMap<>();
        from.forEach((name, n) -> all.put(name, (int) n.number()));
        return all;
    }

    private static Thing thing(Tree g, Prices prices) {
        ItemTag tag = tag(g);
        double count = Math.max(1, g.number("n"));
        String name = name(g) + (count > 1 ? " x" + (int) count : "");
        // Uma pilha de material vale o que se recebe na venda; um item montado, o que custa montar outro
        if (tag.plain() && prices.bazaar(tag.key())) return new Thing(name, g.text("p"), "", count * prices.of(tag.key()), g.yes("b"), List.of());
        List<Part> parts = tag.parts(prices);
        return new Thing(name, g.text("p"), "", count * ItemValue.sum(parts), g.yes("b"), parts);
    }

    static String name(Tree g) {
        String given = g.text("t").replaceAll("§.|[^\\p{L}\\p{Nd}\\p{Punct} ]", "").strip();
        String key = g.text("k");
        // Um pet guardado como item: "PET-ENDER_DRAGON-LEGENDARY"
        return !given.isEmpty() ? given : key.startsWith("PET-") ? ItemNames.of(key.substring(4, Math.max(4, key.lastIndexOf('-')))) : ItemNames.item(key);
    }

    private static Thing pet(Tree p, Prices prices) {
        List<Part> parts = new ArrayList<>();
        parts.add(new Part(p.text("price"), pet(p.text("price"), p.number("exp"), p.number("xpTo100"), p.number("level"), prices)));
        if (prices.buy(p.text("heldItem")) > 0) parts.add(new Part(p.text("heldItem"), prices.buy(p.text("heldItem"))));
        return new Thing(PlayerPages.pet(p), "pets", p.text("tier"), ItemValue.sum(parts), false, parts);
    }

    /** Entre o nível 1 e o 100 o preço sobe junto com o XP; do 100 ao 200, junto com o nível. */
    static double pet(String key, double exp, double full, double level, Prices prices) {
        double low = prices.buy(key);
        double high = prices.buy(key + "-100");
        if (high <= 0) return low;
        if (low <= 0 || full <= 0) return level >= 100 ? high : low;
        if (level < 100) return low + Math.max(0, high - low) * Math.min(1, exp / full);
        double top = prices.buy(key + "-200");
        return top > high ? high + (top - high) * Math.min(1, (level - 100) / STEPS) : high;
    }
}
