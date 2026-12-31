package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.UnaryOperator;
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

    private static final Pattern PET = Pattern.compile("\\[Lvl \\d+] (.+)");
    private static final String CHEST_KEY = "Dungeon Chest Key";

    /** @param key o nome na lista de preços, para achar o desenho; vazio se não se sabe */
    public record Item(String name, double worth, String key) { }

    /** Um baú já somado. @param cost as moedas e a chave que ele pede */
    public record Chest(String name, List<Item> items, double cost, boolean key) {
        public double value() { return items.stream().mapToDouble(Item::worth).sum(); }

        public double profit() { return value() - cost; }

        /** O que mais vale primeiro. */
        public List<Item> sorted() { return items.stream().sorted(Comparator.comparingDouble(Item::worth).reversed()).toList(); }
    }

    /**
     * Um baú da lista do Croesus, pela descrição.
     * @param tier diz a raridade de uma linha, que é o que separa o preço de um pet do de outro
     */
    public static Chest read(String name, List<String> lore, UnaryOperator<String> tier, Prices prices, boolean essence) {
        List<Item> items = new ArrayList<>();
        boolean inside = false;
        for (String line : lore) {
            String text = line.strip();
            if (text.startsWith("Contents")) inside = true;
            else if (text.isEmpty()) inside = false;
            else if (inside && (essence || !ESSENCE.matcher(text).matches())) items.add(item(text, tier.apply(line), prices));
        }
        boolean key = needsKey(lore);
        return new Chest(name, items, cost(lore) + (key ? prices.buy("DUNGEON_CHEST_KEY") : 0), key);
    }

    /** O segundo baú de uma corrida pede uma chave. */
    public static boolean needsKey(List<String> lore) {
        boolean cost = false;
        for (String line : lore) {
            String text = line.strip();
            if (text.equals("Cost")) cost = true;
            else if (text.isEmpty()) cost = false;
            else if (cost && text.equals(CHEST_KEY)) return true;
        }
        return false;
    }

    public static boolean essence(String name) { return ESSENCE.matcher(name.strip()).matches(); }

    /** O que há dentro, sem preço: o valor é visto de novo a cada cotação. */
    static List<ChestMemory.Part> parts(List<String> lore, UnaryOperator<String> tier, Prices prices) {
        List<ChestMemory.Part> all = new ArrayList<>();
        boolean inside = false;
        for (String line : lore) {
            String text = line.strip();
            if (text.startsWith("Contents")) inside = true;
            else if (text.isEmpty()) inside = false;
            else if (inside) {
                Found found = found(text, tier.apply(line), prices);
                all.add(new ChestMemory.Part(text, found.key, found.count));
            }
        }
        return all;
    }

    /** Um item do menu pelo nome escrito, como "Wither Essence x12". */
    public static ChestMemory.Part part(String name, Prices prices) {
        Found found = find(name, prices);
        return new ChestMemory.Part(name, found.key, found.count);
    }

    private static Found found(String name, String tier, Prices prices) {
        Matcher pet = PET.matcher(name);
        return pet.matches() ? new Found("PET-" + id(pet.group(1)) + "-" + tier, 1) : find(name, prices);
    }

    private static Item item(String name, String tier, Prices prices) {
        Found found = found(name, tier, prices);
        return new Item(name, prices.of(found.key) * found.count, found.key);
    }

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

    private record Found(String key, double count) { }

    /** Preço de um item pelo nome escrito, como "Wither Essence x12" ou "Enchanted Book (Rend I)". */
    public static double worth(String name, Prices prices) {
        Found found = find(name, prices);
        return prices.of(found.key) * found.count;
    }

    public static String key(String name, Prices prices) { return find(name, prices).key; }

    private static Found find(String name, Prices prices) {
        String text = name.replace("✪", "").strip();
        Matcher essence = ESSENCE.matcher(text);
        if (essence.matches()) return new Found("ESSENCE_" + essence.group(1).toUpperCase(Locale.ROOT), essence.group(2) == null ? 1 : number(essence.group(2)));
        Matcher amount = AMOUNT.matcher(text);
        double count = 1;
        if (amount.matches()) {
            text = amount.group(1);
            count = number(amount.group(2));
        }
        Matcher book = BOOK.matcher(text);
        if (book.matches()) {
            String base = id(book.group(1)) + "_" + ROMAN.getOrDefault(book.group(2), 1);
            return new Found((prices.of("ENCHANTMENT_" + base) > 0 ? "ENCHANTMENT_" : "ENCHANTMENT_ULTIMATE_") + base, count);
        }
        // "Fine Onyx Gemstone" é FINE_ONYX_GEM
        if (text.matches("(?:Rough|Flawed|Fine|Flawless|Perfect) \\w+ Gemstone")) return new Found(id(text.substring(0, text.length() - 5)), count);
        if (text.endsWith(" Shard")) return new Found("SHARD_" + id(text.substring(0, text.length() - 6)), count);
        return new Found(ODD.getOrDefault(text, id(text)), count);
    }

    private static String id(String name) {
        return name.toUpperCase(Locale.ROOT).replace("'S", "").replaceAll("[^A-Z0-9]+", "_").replaceAll("^_|_$", "");
    }

    private static double number(String text) { return Digits.real(text); }
}
