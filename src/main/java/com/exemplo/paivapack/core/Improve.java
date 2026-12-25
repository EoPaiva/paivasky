package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.PlayerPages.Block;
import com.exemplo.paivapack.core.PlayerPages.Line;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** O que mais compensa melhorar em um perfil, do mais barato ao mais caro. */
public final class Improve {
    private static final Set<String> WORN = Set.of("armor", "equipment");
    private static final List<String> TIERS = List.of("COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC");
    private static final int LISTED = 24;
    /** Falta pouco para o próximo nível. */
    private static final double NEAR = 0.7;

    private Improve() { }

    /** @param prices nulo enquanto não chegam; @param catalog a lista de itens, ou nulo */
    static List<Block> of(Tree m, Prices prices, Catalog catalog) {
        List<Block> all = new ArrayList<>();
        if (prices != null && m.yes("api.inventories")) {
            if (catalog != null) all.add(accessories(m, prices, catalog.entries()));
            all.add(worn(m, prices));
            if (catalog != null) all.add(recombobulate(m, prices, catalog));
        }
        if (prices != null) all.add(new Block(t("Doações baratas ao museu", "Cheap museum donations"), donations(m, prices, catalog, 14)));
        all.add(near(m));
        return all;
    }

    private static Set<String> owned(Tree m) {
        Set<String> owned = new HashSet<>();
        for (Tree id : m.list("stats.accessories.owned")) owned.add(id.text());
        return owned;
    }

    private static Block accessories(Tree m, Prices prices, Collection<Catalog.Entry> catalog) {
        List<Accessories.Missing> missing = Accessories.missing(owned(m), catalog, prices::buy);
        List<Line> lines = new ArrayList<>();
        for (Accessories.Missing a : missing.subList(0, Math.min(LISTED, missing.size()))) {
            lines.add(new Line(a.name(), Prices.format(a.price()), -1, PlayerPages.WHITE,
                    List.of("+" + a.power() + " Accessory Power", Prices.format(a.each()) + t(" por ponto", " per point")), market(prices, a.id(), a.name())));
        }
        return new Block(t("Acessórios que faltam: ", "Missing accessories: ") + missing.size(), lines);
    }

    /** O que ainda cabe na armadura e no equipamento em uso, uma linha por melhoria. */
    private static Block worn(Tree m, Prices prices) {
        Map<String, List<String>> pieces = new LinkedHashMap<>();
        Map<String, Integer> books = new HashMap<>();
        for (Tree g : m.list("goods")) {
            if (!WORN.contains(g.text("p"))) continue;
            Map<String, Integer> counts = Wealth.tag(g).counts();
            int potatoes = counts.getOrDefault("hot_potato_count", 0);
            Map<String, Integer> wanted = new LinkedHashMap<>();
            if (g.text("p").equals("armor")) {
                wanted.put("HOT_POTATO_BOOK", Math.max(0, 10 - potatoes));
                wanted.put("FUMING_POTATO_BOOK", Math.max(0, 15 - Math.max(10, potatoes)));
            }
            wanted.put("RECOMBOBULATOR_3000", counts.containsKey("rarity_upgrades") ? 0 : 1);
            wanted.forEach((id, n) -> {
                if (n == 0 || prices.buy(id) <= 0) return;
                pieces.computeIfAbsent(id, k -> new ArrayList<>()).add(Wealth.name(g) + ": " + Prices.format(n * prices.buy(id)));
                books.merge(id, n, Integer::sum);
            });
        }
        List<Line> lines = new ArrayList<>();
        books.entrySet().stream().sorted(Comparator.comparingDouble(e -> e.getValue() * prices.buy(e.getKey())))
                .forEach(e -> lines.add(new Line(e.getValue() + "x " + ItemNames.item(e.getKey()), Prices.format(e.getValue() * prices.buy(e.getKey())), -1, PlayerPages.WHITE, pieces.get(e.getKey()))));
        return new Block(t("Na armadura e no equipamento", "On armor and equipment"), lines);
    }

    /** Subir a raridade de um acessório também rende poder mágico. */
    private static Block recombobulate(Tree m, Prices prices, Catalog catalog) {
        double cost = prices.buy("RECOMBOBULATOR_3000");
        Set<String> plain = owned(m);
        for (Tree g : m.list("goods")) if (g.whole("c.rarity_upgrades") > 0) plain.remove(g.text("k"));
        Map<Integer, Integer> gains = new TreeMap<>(Comparator.reverseOrder());
        for (String id : plain) {
            Catalog.Entry e = catalog.get(id);
            int tier = e == null ? -1 : TIERS.indexOf(e.tier());
            if (tier >= 0 && tier < TIERS.size() - 1) gains.merge(Accessories.power(TIERS.get(tier + 1)) - Accessories.power(TIERS.get(tier)), 1, Integer::sum);
        }
        List<Line> lines = new ArrayList<>();
        if (cost > 0) gains.forEach((gain, n) -> lines.add(new Line(n + (n == 1 ? t(" acessório, +", " accessory, +") : t(" acessórios, +", " accessories, +")) + gain + " AP", Prices.format(cost), -1, PlayerPages.WHITE,
                List.of(t("1 Recombobulator 3000 em cada", "1 Recombobulator 3000 on each"), Prices.format(cost / gain) + t(" por ponto", " per point")))));
        return new Block(t("Recombobular acessórios", "Recombobulate accessories"), lines);
    }

    /** @return o que falta doar e tem preço, começando pelo mais barato; um conjunto vale a soma das peças */
    static List<Line> donations(Tree m, Prices prices, Catalog catalog, int most) {
        record Gift(String id, double cost, List<String> pieces) { }
        List<Gift> gifts = new ArrayList<>();
        for (Tree wing : m.list("museum.wings")) wing.children("missing").forEach((id, set) -> {
            List<String> pieces = set.list("").stream().map(Tree::text).toList();
            double cost = 0;
            for (String piece : pieces.isEmpty() ? List.of(id) : pieces) {
                double price = prices.buy(piece);
                if (price <= 0) return;
                cost += price;
            }
            gifts.add(new Gift(id, cost, pieces));
        });
        gifts.sort(Comparator.comparingDouble(Gift::cost));
        return gifts.stream().limit(most).map(g -> new Line(g.pieces.size() < 2 ? name(g.pieces.isEmpty() ? g.id : g.pieces.getFirst(), catalog) : ItemNames.of(g.id) + ", " + g.pieces.size() + t(" peças", " pieces"),
                Prices.format(g.cost), -1, PlayerPages.WHITE, g.pieces.stream().map(p -> name(p, catalog)).toList(),
                g.pieces.size() > 1 ? "" : market(prices, g.pieces.isEmpty() ? g.id : g.pieces.getFirst(), name(g.pieces.isEmpty() ? g.id : g.pieces.getFirst(), catalog)))).toList();
    }

    /** O comando que abre a busca deste item onde ele é vendido. */
    public static String market(Prices prices, String id, String name) {
        return (prices.bazaar(id) ? "bz " : "ahs ") + name.replaceAll("[^\\p{ASCII}]", "").strip();
    }

    private static String name(String id, Catalog catalog) {
        Catalog.Entry known = catalog == null ? null : catalog.get(id);
        return known == null ? ItemNames.item(id) : known.name();
    }

    private static Block near(Tree m) {
        List<Line> lines = new ArrayList<>();
        m.children("stats.skills.levels").forEach((name, s) -> {
            double next = s.number("xpForNext");
            double part = next > 0 ? s.number("xpCurrent") / next : 0;
            if (part >= NEAR) lines.add(close(ItemNames.of(name) + " " + (s.whole("level") + 1), next - s.number("xpCurrent"), part));
        });
        PlayerPages.SLAYERS.forEach((id, name) -> {
            Tree s = m.at("stats.slayer.bosses." + id);
            double next = s.number("xpForNext");
            double part = next > 0 ? s.number("xp") / next : 0;
            if (part >= NEAR) lines.add(close(name + " " + (s.whole("level") + 1), next - s.number("xp"), part));
        });
        lines.sort((a, b) -> Float.compare(b.part(), a.part()));
        return new Block(t("Quase no próximo nível", "Close to the next level"), lines);
    }

    private static Line close(String name, double left, double part) {
        return new Line(name, t("faltam ", "") + PlayerPages.count(left) + t("", " left"), (float) part, PlayerPages.WHITE, List.of());
    }
}
