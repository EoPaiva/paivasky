package com.exemplo.paivapack.core;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;

/** Transforma o código de um item ou de uma habilidade no nome que o jogador lê. */
public final class ItemNames {
    private static final Set<String> SMALL = Set.of("OF", "THE", "AND", "IN", "TO", "A");
    /** Códigos que o Hypixel guardou da versão 1.8 e que não dizem o nome do item. */
    private static final Map<String, String> OLD = Map.ofEntries(Map.entry("INK_SACK", "Ink Sac"), Map.entry("INK_SACK:3", "Cocoa Beans"),
            Map.entry("INK_SACK:4", "Lapis Lazuli"), Map.entry("CARROT_ITEM", "Carrot"), Map.entry("POTATO_ITEM", "Potato"),
            Map.entry("NETHER_STALK", "Nether Wart"), Map.entry("MUSHROOM_COLLECTION", "Mushroom"), Map.entry("RAW_FISH", "Raw Cod"),
            Map.entry("RAW_FISH:1", "Raw Salmon"), Map.entry("RAW_FISH:2", "Clownfish"), Map.entry("RAW_FISH:3", "Pufferfish"),
            Map.entry("LOG", "Oak Log"), Map.entry("LOG:1", "Spruce Log"), Map.entry("LOG:2", "Birch Log"), Map.entry("LOG:3", "Jungle Log"),
            Map.entry("LOG_2", "Acacia Log"), Map.entry("LOG_2:1", "Dark Oak Log"), Map.entry("ENDER_STONE", "End Stone"),
            Map.entry("SULPHUR", "Gunpowder"), Map.entry("SULPHUR_ORE", "Sulphur"), Map.entry("SAND:1", "Red Sand"),
            Map.entry("GEMSTONE_COLLECTION", "Gemstone"), Map.entry("PORK", "Raw Porkchop"), Map.entry("MUTTON", "Raw Mutton"),
            Map.entry("RAW_CHICKEN", "Raw Chicken"), Map.entry("WATER_LILY", "Lily Pad"), Map.entry("QUARTZ", "Nether Quartz"),
            Map.entry("TITANIUM_ORE", "Titanium"), Map.entry("MITHRIL_ORE", "Mithril"), Map.entry("METAL_HEART", "Living Metal Heart"),
            Map.entry("WILTED_BERBERIS", "Wilted Berberis"), Map.entry("DOUBLE_PLANT", "Sunflower"));

    /** O Hypixel trocou o nome destes encantamentos e deixou o código antigo. */
    private static final Map<String, String> ENCHANTS = Map.ofEntries(Map.entry("AIMING", "Dragon Tracer"), Map.entry("ARCANE", "Woodsplitter"),
            Map.entry("COUNTER_STRIKE", "Counter-Strike"), Map.entry("DRAGON_HUNTER", "Gravity"), Map.entry("FEROCIOUS_MANA", "Vivacious Vitality"),
            Map.entry("HARDENED_MANA", "Hardened Vitality"), Map.entry("MAGMARIZER", "Pyroclasm"), Map.entry("MANA_VAMPIRE", "Vampiric Vitality"),
            Map.entry("PRISTINE", "Prismatic"), Map.entry("STRONG_MANA", "Strong Vitality"), Map.entry("SYPHON", "Drain"),
            Map.entry("TRIPLE_STRIKE", "Triple-Strike"), Map.entry("TURBO_CACTUS", "Turbo-Cacti"), Map.entry("TURBO_COCO", "Turbo-Cocoa"),
            Map.entry("BOBBIN_TIME", "Bobbin' Time"), Map.entry("JERRY", "Ultimate Jerry"), Map.entry("REITERATE", "Duplex"), Map.entry("WISE", "Ultimate Wise"));
    /** A lista oficial, que chega depois; nulo quando ela não conhece o código. */
    private static volatile UnaryOperator<String> official = id -> null;

    private ItemNames() { }

    public static void official(UnaryOperator<String> names) { official = names; }

    /** O nome de um item: o da lista oficial do Hypixel e, se ela não tem, o código arrumado. */
    public static String item(String id) {
        String now = official.apply(id);
        if (now != null) return now;
        if (id.startsWith("ENCHANTMENT_")) return enchant(id);
        return id.startsWith("SHARD_") ? of(id.substring(6)) + " Shard" : of(id);
    }

    /** O nome atual de um encantamento, com ou sem o começo do código e com o nível se ele vier junto. */
    public static String enchant(String id) {
        String key = id.toUpperCase(Locale.ROOT).replaceFirst("^ENCHANTMENT_", "").replaceFirst("^ULTIMATE_", "");
        int end = key.replaceFirst("[_;]\\d+$", "").length();
        String bare = key.substring(0, end);
        String name = ENCHANTS.get(bare);
        if (name == null) name = bare.startsWith("TURBO_") ? "Turbo-" + of(bare.substring(6)) : of(bare);
        return end == key.length() ? name : name + " " + key.substring(end + 1);
    }

    public static String of(String id) {
        String known = OLD.get(id);
        if (known != null) return known;
        StringBuilder name = new StringBuilder();
        for (String word : id.toUpperCase(Locale.ROOT).split("[_ :;]+")) {
            if (word.isEmpty()) continue;
            if (!name.isEmpty()) name.append(' ');
            if (!name.isEmpty() && SMALL.contains(word)) name.append(word.toLowerCase(Locale.ROOT));
            else name.append(word.charAt(0)).append(word.substring(1).toLowerCase(Locale.ROOT));
        }
        return name.toString();
    }
}
