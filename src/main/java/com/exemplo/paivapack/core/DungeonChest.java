package com.exemplo.paivapack.core;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Quanto vale um baú de dungeon ou de Kuudra, pela descrição dele. */
public final class DungeonChest {
    private static final Pattern NAME = Pattern.compile("(?:Wood|Gold|Diamond|Emerald|Obsidian|Bedrock|Free|Paid)(?: Chest)?");
    private static final Pattern ESSENCE = Pattern.compile("(\\w+) Essence(?: x([\\d,]+))?");
    private static final Pattern AMOUNT = Pattern.compile("(.+?) x([\\d,]+)");
    private static final Pattern BOOK = Pattern.compile("Enchanted Book \\((.+) ([IVX]+)\\)");
    private static final Pattern COST = Pattern.compile("([\\d,]+) Coins");
    private static final Map<String, Integer> ROMAN = Map.of("I", 1, "II", 2, "III", 3, "IV", 4, "V", 5, "VI", 6, "VII", 7, "VIII", 8, "IX", 9, "X", 10);
    /** Itens cujo código no jogo não segue o nome. */
    private static final Map<String, String> ODD = Map.ofEntries(Map.entry("Adaptive Blade", "STONE_BLADE"),
            Map.entry("Spirit Shortbow", "ITEM_SPIRIT_BOW"), Map.entry("Spirit Boots", "THORNS_BOOTS"), Map.entry("Spirit Stone", "SPIRIT_DECOY"),
            Map.entry("Warped Stone", "AOTE_STONE"), Map.entry("Giant's Sword", "GIANTS_SWORD"), Map.entry("Necron Dye", "DYE_NECRON"),
            Map.entry("Shadow Warp", "SHADOW_WARP_SCROLL"), Map.entry("Wither Shield", "WITHER_SHIELD_SCROLL"),
            Map.entry("Implosion", "IMPLOSION_SCROLL"), Map.entry("Wither Cloak Sword", "WITHER_CLOAK"), Map.entry("Dungeon Disc", "DUNGEON_DISC_1"),
            Map.entry("Clown Disc", "DUNGEON_DISC_2"), Map.entry("Watcher Disc", "DUNGEON_DISC_3"), Map.entry("Old Disc", "DUNGEON_DISC_4"),
            Map.entry("Necron Disc", "DUNGEON_DISC_5"));

    private DungeonChest() { }

    public static boolean is(String name) { return NAME.matcher(name.strip()).matches(); }

    /** O preço para abrir; zero se é de graça. */
    public static double cost(List<String> lore) {
        boolean contents = false;
        for (String line : lore) {
            String text = line.strip();
            if (text.startsWith("Contents")) contents = true;
            else if (text.isEmpty()) contents = false;
            Matcher m = COST.matcher(text);
            if (!contents && m.matches()) return number(m.group(1));
        }
        return 0;
    }

    /** O que há dentro, sem descontar o preço. Item sem preço conhecido vale zero. */
    public static double contents(List<String> lore, Prices prices) {
        double sum = 0;
        boolean inside = false;
        for (String line : lore) {
            String text = line.strip();
            if (text.startsWith("Contents")) inside = true;
            else if (text.isEmpty()) inside = false;
            else if (inside) sum += worth(text, prices);
        }
        return sum;
    }

    /** Preço de um item pelo nome escrito, como "Wither Essence x12" ou "Enchanted Book (Rend I)". */
    public static double worth(String name, Prices prices) {
        String text = name.replace("✪", "").strip();
        Matcher essence = ESSENCE.matcher(text);
        if (essence.matches()) {
            return prices.of("ESSENCE_" + essence.group(1).toUpperCase(Locale.ROOT)) * (essence.group(2) == null ? 1 : number(essence.group(2)));
        }
        Matcher amount = AMOUNT.matcher(text);
        double count = 1;
        if (amount.matches()) {
            text = amount.group(1);
            count = number(amount.group(2));
        }
        Matcher book = BOOK.matcher(text);
        if (book.matches()) {
            String base = id(book.group(1)) + "_" + ROMAN.getOrDefault(book.group(2), 1);
            double normal = prices.of("ENCHANTMENT_" + base);
            return count * (normal > 0 ? normal : prices.of("ENCHANTMENT_ULTIMATE_" + base));
        }
        if (text.endsWith(" Shard")) return count * prices.of("SHARD_" + id(text.substring(0, text.length() - 6)));
        return count * prices.of(ODD.getOrDefault(text, id(text)));
    }

    private static String id(String name) {
        return name.toUpperCase(Locale.ROOT).replace("'S", "").replaceAll("[^A-Z0-9]+", "_").replaceAll("^_|_$", "");
    }

    private static double number(String text) { return Digits.real(text); }
}
