package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Quanto custa montar um item igual, parte por parte: ele limpo, prestígio, estrelas, reforge, livros, gemas e encantamentos.
 * Os custos fixos são da lista oficial do Hypixel, do SkyHanni-REPO, do NotEnoughUpdates-REPO e do SkyHelper-Networth (MIT); os preços são os de agora.
 *
 * @param groups  na ordem em que aparecem; os encantamentos ficam por último
 * @param unknown quantas partes não têm preço e ficaram fora da soma
 */
public record Estimate(List<Group> groups, double coins, int unknown) {
    public static final String COIN = "SKYBLOCK_COIN";

    /** @param key na lista de preços @param level o nível de um encantamento; zero em um item @param coins de todos juntos; zero sem preço */
    public record Part(String key, int level, int count, double coins) { }

    /**
     * @param label o que é
     * @param key   o item que dá nome à linha, ou vazio
     * @param note  "10/10", o tier ou o nome do reforge
     * @param parts o que se gasta; vazio quando a linha já diz tudo
     */
    public record Group(String label, String key, String note, double coins, List<Part> parts, boolean enchants) { }

    /** @param coins o custo de cada raridade, ou um só para todas */
    private record Stone(String item, String name, double[] coins) { }

    private record Rise(int level, String item) { }

    private record Table(Map<String, Stone> stones, Map<String, String> before, Map<String, String> after, Map<String, Map<String, Integer>> prestige, Map<String, Map<String, Map<String, Integer>>> slots,
                         Map<String, Map<String, Integer>> dungeon, Map<String, List<Map<String, Integer>>> stars, Map<String, List<Rise>> rises, Map<String, Set<String>> born) { }

    /** Quantas vezes o número guardado no item vale o produto, na ordem em que aparecem. */
    private static final Map<String, String> BOOKS = books();
    private static final List<String> PIECES = List.of("drill_part_engine", "drill_part_fuel_tank", "drill_part_upgrade_module");
    private static final List<String> ROD = List.of("line", "hook", "sinker");
    private static final List<String> BOOSTS = List.of("COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY");
    private static final List<String> TIERS = List.of("HOT", "BURNING", "FIERY", "INFERNAL");
    private static final int DUNGEON_STARS = 5;
    private static final int POTATOES = 10;
    private static final int FUMING = 5;
    /** A Eficiência só vai até aqui com livros; o resto é Silex. */
    private static final int BOOK_EFFICIENCY = 5;
    private static final double THUNDER = 50_000;
    private static final double MOST_THUNDER = 5_000_000;
    private static Table table;

    private static Map<String, String> books() {
        Map<String, String> all = new LinkedHashMap<>();
        String[] pairs = ("stats_book BOOK_OF_STATS art_of_war_count THE_ART_OF_WAR artOfPeaceApplied THE_ART_OF_PEACE ethermerge ETHERWARP_CONDUIT "
                + "tuned_transmission TRANSMISSION_TUNER wood_singularity WOOD_SINGULARITY wood_singularity_count WOOD_SINGULARITY farming_for_dummies_count FARMING_FOR_DUMMIES "
                + "jalapeno_count JALAPENO_BOOK polarvoid POLARVOID_BOOK bookworm_books BOOKWORM_BOOK wet_book_count WET_BOOK mana_disintegrator_count MANA_DISINTEGRATOR "
                + "divan_powder_coating DIVAN_POWDER_COATING levelable_overclocks OVERCLOCKER_3000 sack_pss POCKET_SACK_IN_A_SACK").split(" ");
        for (int i = 0; i < pairs.length; i += 2) all.put(pairs[i], pairs[i + 1]);
        return all;
    }

    // ---- a tabela ----

    private static synchronized Table table() {
        if (table != null) return table;
        Table t = new Table(new HashMap<>(), new HashMap<>(), new HashMap<>(), new HashMap<>(), new HashMap<>(), new HashMap<>(), new HashMap<>(), new HashMap<>(), new HashMap<>());
        Map<String, Map<String, Integer>> costs = new HashMap<>();
        try (var in = new BufferedReader(new InputStreamReader(Estimate.class.getResourceAsStream("/assets/paivapack/dados/valor.txt"), StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null; ) {
                String[] cell = line.split("\t", -1);
                switch (cell[0]) {
                    case "R" -> {
                        String[] each = cell[4].split("/");
                        double[] coins = new double[each.length];
                        for (int i = 0; i < each.length; i++) coins[i] = Double.parseDouble(each[i]);
                        t.stones.put(cell[1], new Stone(cell[2], cell[3], coins));
                    }
                    case "T" -> {
                        t.before.put(cell[1], cell[2]);
                        t.after.put(cell[2], cell[1]);
                        t.prestige.put(cell[1], cost(cell[3]));
                    }
                    case "C" -> costs.put(cell[1], cost(cell[2]));
                    case "S" -> {
                        Map<String, Map<String, Integer>> slots = new LinkedHashMap<>();
                        for (String one : cell[2].split(" ")) slots.put(one.substring(0, one.indexOf('=')), costs.get(one.substring(one.indexOf('=') + 1)));
                        t.slots.put(cell[1], slots);
                    }
                    case "D" -> t.dungeon.put(cell[1], cost(cell[2]));
                    case "E" -> t.stars.put(cell[1], java.util.Arrays.stream(cell[2].split(";")).map(Estimate::cost).toList());
                    case "U" -> t.rises.computeIfAbsent(cell[1], k -> new ArrayList<>()).add(new Rise(Integer.parseInt(cell[2]), cell[3]));
                    case "F" -> t.born.put(cell[1] + cell[2], Set.of(cell[3].split(" ")));
                    default -> { }
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return table = t;
    }

    private static Map<String, Integer> cost(String text) {
        Map<String, Integer> all = new LinkedHashMap<>();
        for (String one : text.split(",")) all.merge(one.substring(0, one.lastIndexOf(':')), Integer.parseInt(one.substring(one.lastIndexOf(':') + 1)), Integer::sum);
        return all;
    }

    private static List<Map<String, Integer>> stars(String id) {
        List<Map<String, Integer>> known = Upgrades.stars(id);
        return known.isEmpty() ? table().stars.getOrDefault(id, List.of()) : known;
    }

    // ---- a conta ----

    /**
     * @param rarity de 0, comum, a 6, divino: o custo de aplicar um reforge pode mudar com ela
     * @return nulo quando não há nada posto no item, ou se ele não é do SkyBlock
     */
    public static Estimate of(ItemTag.Source from, int rarity, Prices prices) {
        String key = PriceKey.of(from);
        if (key == null) return null;
        Sum sum = new Sum(from, prices, from.text("id"));
        if (sum.id.equals("ENCHANTED_BOOK")) { // o livro vale o que está escrito nele; com um só, o preço dele já diz tudo
            if (from.levels("enchantments").size() < 2) return null;
            sum.enchants();
            return new Estimate(List.copyOf(sum.groups), sum.groups.getFirst().coins(), 0);
        }
        sum.base(key);
        sum.reforge(rarity);
        sum.one("rarity_upgrades", "RECOMBOBULATOR_3000");
        sum.prestigeAndStars();
        sum.potatoes();
        BOOKS.forEach(sum::one);
        sum.pieces();
        sum.gems();
        sum.looks(key);
        Map<String, Integer> convert = from.count("dungeon_item") > 0 ? table().dungeon.get(sum.id) : null;
        if (convert != null) sum.group(t("Virou item de dungeon", "Dungeonized"), "", "", sum.parts(convert));
        sum.enchants();
        if (sum.groups.size() < 2) return null;
        return new Estimate(List.copyOf(sum.groups), sum.groups.stream().mapToDouble(Group::coins).sum(), sum.unknown);
    }

    private static final class Sum {
        private final ItemTag.Source from;
        private final Prices prices;
        private final String id;
        private final List<Group> groups = new ArrayList<>();
        /** Os tiers de Kuudra por que a peça passou, do primeiro ao de agora; vazio se ela não tem, ou se o primeiro não está à venda. */
        private final List<String> tiers = new ArrayList<>();
        private int unknown;

        Sum(ItemTag.Source from, Prices prices, String id) {
            this.from = from;
            this.prices = prices;
            this.id = id;
        }

        private Part part(String key, int count) {
            double each = key.equals(COIN) ? 1 : prices.buy(key);
            if (each <= 0) unknown++;
            return new Part(key, 0, count, Math.max(0, each) * count);
        }

        private List<Part> parts(Map<String, Integer> cost) {
            List<Part> all = new ArrayList<>();
            cost.forEach((key, count) -> { if (!key.equals(COIN)) all.add(part(key, count)); });
            if (cost.containsKey(COIN)) all.add(part(COIN, cost.get(COIN)));
            return all;
        }

        private void group(String label, String key, String note, List<Part> parts) {
            if (!parts.isEmpty()) groups.add(new Group(label, key, note, parts.stream().mapToDouble(Part::coins).sum(), parts, false));
        }

        /** Uma peça só: o nome dela já é a linha. */
        private void line(String label, String key, String note, int count) {
            Part p = part(key, count);
            groups.add(new Group(label, key, note, p.coins, List.of(), false));
        }

        private void one(String name, String key) {
            // "stats_book" guarda as mortes, não quantos livros
            int times = name.equals("stats_book") ? Math.min(1, from.count(name)) : from.count(name);
            if (times > 0) line("", key, times > 1 ? times + "x" : "", times);
        }

        void base(String key) {
            for (String at = id; at != null; at = table().before.get(at)) tiers.addFirst(at);
            if (tiers.size() < 2 && !table().after.containsKey(id) || prices.buy(tiers.getFirst()) <= 0) tiers.clear();
            line(t("Item base", "Base item"), tiers.isEmpty() ? key : tiers.getFirst(), "", 1);
        }

        void reforge(int rarity) {
            Stone stone = table().stones.get(from.text("modifier"));
            if (stone == null) return; // o do ferreiro não gasta pedra
            int coins = (int) stone.coins[Math.min(rarity, stone.coins.length - 1)];
            List<Part> parts = new ArrayList<>(List.of(part(stone.item, 1)));
            if (coins > 0) parts.add(part(COIN, coins));
            group("Reforge", "", stone.name, parts);
        }

        void prestigeAndStars() {
            Map<String, Integer> up = new LinkedHashMap<>();
            Map<String, Integer> shine = new LinkedHashMap<>();
            int done = 0;
            for (String tier : tiers) {
                if (tier.equals(tiers.getFirst())) continue;
                table().prestige.get(tier).forEach((k, n) -> up.merge(k, n, Integer::sum));
                for (Map<String, Integer> star : stars(table().before.get(tier))) { // o prestígio pede todas as estrelas do tier de antes
                    star.forEach((k, n) -> shine.merge(k, n, Integer::sum));
                    done++;
                }
            }
            if (!up.isEmpty()) {
                String tier = id.substring(0, id.indexOf('_'));
                group(t("Prestígio", "Prestige"), "", TIERS.contains(tier) ? ItemNames.of(tier) : "", parts(up));
            }
            int level = Math.max(from.count("upgrade_level"), from.count("dungeon_item_level"));
            List<Map<String, Integer>> own = stars(id);
            for (Map<String, Integer> star : own.subList(0, Math.min(level, own.size()))) {
                star.forEach((k, n) -> shine.merge(k, n, Integer::sum));
                done++;
            }
            int most = done - Math.min(level, own.size()) + own.size();
            if (!tiers.isEmpty()) for (String at = table().after.get(id); at != null; at = table().after.get(at)) most += stars(at).size();
            if (done > 0) group(t("Estrelas", "Stars"), "", done + "/" + most, parts(shine));
            int master = Math.min(level, 2 * DUNGEON_STARS) - DUNGEON_STARS;
            if (master <= 0 || own.size() > DUNGEON_STARS) return;
            List<Part> all = new ArrayList<>();
            for (int i = 0; i < master; i++) all.add(part(ItemValue.STARS[i] + "_MASTER_STAR", 1));
            group(t("Estrelas mestre", "Master stars"), "", master + "/" + DUNGEON_STARS, all);
        }

        void potatoes() {
            int used = from.count("hot_potato_count");
            if (used > 0) line("", "HOT_POTATO_BOOK", Math.min(used, POTATOES) + "/" + POTATOES, Math.min(used, POTATOES));
            if (used > POTATOES) line("", "FUMING_POTATO_BOOK", used - POTATOES + "/" + FUMING, used - POTATOES);
        }

        void pieces() {
            String scroll = from.text("power_ability_scroll");
            if (!scroll.isEmpty()) line("", scroll, "", 1);
            group(t("Pergaminhos", "Ability scrolls"), "", "", from.list("ability_scroll").stream().map(s -> part(s, 1)).toList());
            group(t("Peças da broca", "Drill parts"), "", "", PIECES.stream().map(from::text).filter(p -> !p.isEmpty()).map(p -> part(upper(p), 1)).toList());
            group(t("Peças da vara", "Rod parts"), "", "", ROD.stream().map(p -> from.inside(p, "part")).filter(p -> !p.isEmpty()).map(p -> part(upper(p), 1)).toList());
            List<Part> boosters = new ArrayList<>();
            Map<String, Integer> tiered = from.levels("booster_tiers");
            tiered.forEach((name, tier) -> {
                for (int i = 0; i < Math.min(tier, BOOSTS.size()); i++) {
                    String key = upper(name) + "_BOOSTER_" + BOOSTS.get(i);
                    boosters.add(part(i == 0 && prices.buy(upper(name) + "_BOOSTER") > 0 ? upper(name) + "_BOOSTER" : key, 1));
                }
            });
            if (tiered.isEmpty()) for (String name : from.list("boosters")) boosters.add(part(upper(name) + "_BOOSTER", 1));
            group("Boosters", "", "", boosters);
            int thunder = id.equals("PULSE_RING") ? (int) (Math.min(from.count("thunder_charge"), MOST_THUNDER) / THUNDER) : 0;
            if (thunder > 0) line("", "THUNDER_IN_A_BOTTLE", thunder + "x", thunder);
        }

        void gems() {
            Map<String, String> put = from.gems();
            Map<String, Integer> gems = new LinkedHashMap<>();
            for (String gem : ItemValue.gems(put)) gems.merge(gem, 1, Integer::sum);
            group(t("Gemas", "Gemstones"), "", "", parts(gems));
            Map<String, Map<String, Integer>> costs = table().slots.getOrDefault(id, Map.of());
            Set<String> open = new LinkedHashSet<>(from.open());
            for (String slot : put.keySet()) if (!slot.endsWith("_gem")) open.add(slot); // só cabe gema em encaixe aberto
            Map<String, Integer> paid = new LinkedHashMap<>();
            int many = 0;
            for (var slot : costs.entrySet()) {
                if (!open.contains(slot.getKey())) continue;
                slot.getValue().forEach((k, n) -> paid.merge(k, n, Integer::sum));
                many++;
            }
            group(t("Encaixes abertos", "Unlocked slots"), "", many + "/" + costs.size(), parts(paid));
        }

        /** Tinta, skin, runa e enriquecimento; e o item que o pet segura. */
        void looks(String key) {
            String dye = from.text("dye_item");
            if (!dye.isEmpty()) line("", upper(dye), "", 1);
            String skin = from.text("skin");
            if (!skin.isEmpty() && !key.contains(upper(skin))) line("Skin", upper(skin), "", 1);
            if (!key.startsWith("RUNE")) from.levels("runes").forEach((name, level) -> line(t("Runa", "Rune"), "RUNE-" + upper(name) + "-" + level, "", 1));
            String enrichment = from.text("talisman_enrichment");
            if (!enrichment.isEmpty()) line("", "TALISMAN_ENRICHMENT_" + upper(enrichment), "", 1);
            if (!id.equals("PET")) return;
            try {
                JsonObject pet = JsonParser.parseString(from.text("petInfo")).getAsJsonObject();
                if (pet.has("heldItem") && pet.get("heldItem").isJsonPrimitive()) line(t("Segura", "Holding"), pet.get("heldItem").getAsString(), "", 1);
                if (pet.has("skin") && pet.get("skin").isJsonPrimitive()) line("Skin", "PET_SKIN_" + pet.get("skin").getAsString(), "", 1);
            } catch (JsonParseException | IllegalStateException e) {
                // dados quebrados: fica só o preço do pet
            }
        }

        void enchants() {
            List<Part> all = new ArrayList<>();
            from.levels("enchantments").forEach((name, level) -> {
                if (table().born.getOrDefault(name + level, Set.of()).contains(id)) return;
                int books = level;
                if (name.equals("efficiency") && level > BOOK_EFFICIENCY && !id.startsWith("PROMISING_")) {
                    books = BOOK_EFFICIENCY;
                    int silex = level - BOOK_EFFICIENCY - (id.equals("STONK_PICKAXE") ? 1 : 0);
                    if (silex > 0) all.add(new Part("SIL_EX", 0, silex, prices.buy("SIL_EX") * silex));
                }
                for (Rise rise : table().rises.getOrDefault(name, List.of())) {
                    if (level <= rise.level) continue;
                    books = Math.min(books, rise.level);
                    all.add(new Part(rise.item, 0, 1, prices.buy(rise.item)));
                }
                all.add(new Part(name, books, 1, ItemValue.enchant(name, books, prices)));
            });
            all.sort(Comparator.comparingDouble(Part::coins).reversed().thenComparing(Part::key));
            if (!all.isEmpty()) groups.add(new Group(t("Encantamentos", "Enchantments"), "", "", all.stream().mapToDouble(Part::coins).sum(), all, true));
        }

        private static String upper(String text) { return text.toUpperCase(Locale.ROOT); }
    }
}
