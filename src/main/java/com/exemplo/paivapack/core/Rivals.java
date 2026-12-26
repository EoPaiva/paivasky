package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Os anúncios parecidos com o item do jogador, e quanto pedir por ele. */
public final class Rivals {
    /** @param who quem anunciou @param level o nível do pet, ou zero */
    public record Ask(double coins, String who, int level, int rarity, ItemTag.Source item) { }

    /**
     * O que se sabe do preço de um item; zero é não saber.
     *
     * @param full    o preço dele limpo mais o de tudo que foi posto nele
     * @param craft   o mesmo, mas fabricando o item em vez de comprar
     * @param similar o anúncio mais barato com melhorias iguais ou melhores
     * @param level   o nível do pet, ou zero
     * @param waiting os parecidos ainda não chegaram
     */
    public record Quote(double lowest, double full, double craft, double similar, int level, boolean waiting) {
        /** O preço do item limpo não serve para este. */
        public boolean special() { return level > 1 || full > lowest * MATTERS; }

        /** O que já vai escrito na placa; zero é deixar vazia. */
        public double fill() {
            if (!special()) return lowest > 1 ? BinPrice.under(lowest) : 0;
            if (similar > 1) return BinPrice.under(similar);
            return waiting || level > 1 ? 0 : Math.floor(full);
        }
    }

    /** Quantos anúncios vêm em cada página. */
    public static final int PAGE = 10;
    /** O que foi posto no item só conta se muda o valor. */
    private static final double MATTERS = 1.02;
    /** Com menos que isto das melhorias do jogador, o anúncio é de um item pior. */
    private static final double ALIKE = 0.85;
    private static final Pattern LEVEL = Pattern.compile("\\[Lvl (\\d+)]");
    private static final List<String> TIERS = List.of("COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC", "DIVINE");
    private static final String RUNE = "RUNE_";
    /** Os nomes que o SkyCofl encurta. */
    private static final Map<String, String> SHORT = Map.of("hot_potato_count", "hpc");

    private Rivals() { }

    public static String url(String key, ItemTag.Source mine, int level, int page) {
        String url = Cofl.listings(key);
        List<String> asked = new ArrayList<>();
        if (level > 1) asked.add("PetLevel=" + level + "-200");
        if (level == 0 && mine.count("rarity_upgrades") > 0) asked.add("Recombobulated=true");
        int stars = Math.min(10, mine.count("upgrade_level"));
        if (level == 0 && stars > 0) asked.add("Stars=" + stars + "-10");
        asked.add("page=" + page);
        return url + (url.contains("?") ? "&" : "?") + String.join("&", asked);
    }

    /** Do mais barato ao mais caro. */
    public static List<Ask> read(String json) {
        List<Ask> all = new ArrayList<>();
        for (Tree t : Tree.parse(json).list("")) {
            double coins = t.number("startingBid");
            if (coins > 0) all.add(new Ask(coins, t.text("auctioneerId"), level(t.text("itemName")), Math.max(0, TIERS.indexOf(t.text("tier"))), new Listed(t)));
        }
        all.sort(Comparator.comparingDouble(Ask::coins));
        return all;
    }

    public static int level(String name) {
        Matcher m = LEVEL.matcher(name.replaceAll("§.", ""));
        return m.find() ? Digits.whole(m.group(1)) : 0;
    }

    /** O mais barato que quem compra escolheria no lugar deste, ou zero. @param me o próprio jogador, que não concorre consigo */
    public static double best(ItemTag.Source mine, int rarity, int level, String me, List<Ask> all, Prices prices) {
        double added = level > 0 ? 0 : added(mine, rarity, prices);
        for (Ask a : all) {
            if (!me.isEmpty() && a.who.equals(me)) continue;
            if (level > 0 ? a.level >= level : added(a.item, a.rarity, prices) >= added * ALIKE) return a.coins;
        }
        return 0;
    }

    /** Quanto vale só o que foi posto no item. */
    private static double added(ItemTag.Source item, int rarity, Prices prices) {
        Estimate e = Estimate.of(item, rarity, prices);
        return e == null ? 0 : e.coins() - e.groups().getFirst().coins();
    }

    /** Um anúncio, lido como se fosse o item na mão. */
    private record Listed(Tree tree, Map<String, Tree> flat) implements ItemTag.Source {
        Listed(Tree tree) { this(tree, tree.at("flatNbt").children("")); }

        @Override
        public String text(String name) {
            if (name.equals("id")) return tree.text("tag");
            if (name.equals("modifier")) return tree.text("reforge").toLowerCase(Locale.ROOT).replace(' ', '_');
            return flat.getOrDefault(SHORT.getOrDefault(name, name), Tree.NOTHING).text();
        }

        @Override public int count(String name) { return (int) Digits.real(text(name)); }

        @Override
        public Map<String, Integer> levels(String name) {
            Map<String, Integer> all = new LinkedHashMap<>();
            if (name.equals("enchantments")) for (Tree e : tree.list("enchantments")) all.put(e.text("type"), (int) e.number("level"));
            if (name.equals("runes")) flat.forEach((key, value) -> { if (key.startsWith(RUNE)) all.put(key.substring(RUNE.length()), count(key)); });
            return all;
        }

        @Override public List<String> list(String name) { return text(name).isEmpty() ? List.of() : List.of(text(name).split(" ")); }

        @Override
        public Map<String, String> gems() {
            Map<String, String> all = new LinkedHashMap<>();
            flat.forEach((key, value) -> { if (key.matches("[A-Z]+_\\d(?:_gem)?")) all.put(key, value.text()); });
            return all;
        }

        @Override public List<String> open() { return text("unlocked_slots").isEmpty() ? List.of() : List.of(text("unlocked_slots").split(",")); }
    }
}
