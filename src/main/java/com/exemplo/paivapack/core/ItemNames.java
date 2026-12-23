package com.exemplo.paivapack.core;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Transforma o código de um item ou de uma habilidade no nome que o jogador lê. */
public final class ItemNames {
    private static final Set<String> SMALL = Set.of("OF", "THE", "AND", "IN", "TO", "A");
    /** Códigos que o Hypixel guardou da versão 1.8 e que não dizem o nome do item. */
    private static final Map<String, String> OLD = Map.ofEntries(Map.entry("INK_SACK", "Ink Sac"), Map.entry("INK_SACK:3", "Cocoa Beans"),
            Map.entry("INK_SACK:4", "Lapis Lazuli"), Map.entry("CARROT_ITEM", "Carrot"), Map.entry("POTATO_ITEM", "Potato"),
            Map.entry("NETHER_STALK", "Nether Wart"), Map.entry("MUSHROOM_COLLECTION", "Mushroom"), Map.entry("RAW_FISH", "Raw Fish"),
            Map.entry("RAW_FISH:1", "Raw Salmon"), Map.entry("RAW_FISH:2", "Clownfish"), Map.entry("RAW_FISH:3", "Pufferfish"),
            Map.entry("LOG", "Oak Log"), Map.entry("LOG:1", "Spruce Log"), Map.entry("LOG:2", "Birch Log"), Map.entry("LOG:3", "Jungle Log"),
            Map.entry("LOG_2", "Acacia Log"), Map.entry("LOG_2:1", "Dark Oak Log"), Map.entry("ENDER_STONE", "End Stone"),
            Map.entry("SULPHUR", "Gunpowder"), Map.entry("SULPHUR_ORE", "Sulphur"), Map.entry("SAND:1", "Red Sand"),
            Map.entry("GEMSTONE_COLLECTION", "Gemstone"), Map.entry("PORK", "Raw Porkchop"), Map.entry("MUTTON", "Mutton"),
            Map.entry("RAW_CHICKEN", "Raw Chicken"), Map.entry("WATER_LILY", "Lily Pad"), Map.entry("QUARTZ", "Nether Quartz"),
            Map.entry("TITANIUM_ORE", "Titanium"), Map.entry("MITHRIL_ORE", "Mithril"), Map.entry("METAL_HEART", "Living Metal Heart"),
            Map.entry("WILTED_BERBERIS", "Wilted Berberis"), Map.entry("DOUBLE_PLANT", "Sunflower"));

    private ItemNames() { }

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
