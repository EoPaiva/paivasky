package com.exemplo.paivapack.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/** O que cada reforge do ferreiro dá, por tipo de item e raridade. Os números são do NotEnoughUpdates-REPO (MIT). */
public final class Reforges {
    /** @param stats o código do atributo e o valor em cada raridade, de comum a divino */
    public record Reforge(String group, String name, Map<String, double[]> stats) {
        /** Se é esta que está no item. O jogo escreve "odd_sword", "rich_bow" ou "green_thumb". */
        public boolean is(String modifier) {
            String key = name.toLowerCase(Locale.ROOT).replace("'s", "").replace(' ', '_').replace('-', '_');
            return modifier.equals(key) || modifier.startsWith(key + "_");
        }

        /** "40 Str, 125 Int", do maior ao menor, no máximo {@code most}. */
        public String text(int rarity, int most) {
            return stats.entrySet().stream().sorted((a, b) -> Double.compare(Math.abs(b.getValue()[rarity]), Math.abs(a.getValue()[rarity]))).limit(most)
                    .map(e -> number(e.getValue()[rarity]) + " " + SHORT.getOrDefault(e.getKey(), e.getKey())).collect(Collectors.joining(", "));
        }
    }

    private static final Map<String, String> SHORT = Map.ofEntries(Map.entry("str", "Str"), Map.entry("cc", "CC"), Map.entry("cd", "CD"), Map.entry("def", "Def"),
            Map.entry("hp", "HP"), Map.entry("int", "Int"), Map.entry("spd", "Speed"), Map.entry("bas", "Atk Speed"), Map.entry("as", "Atk Speed"),
            Map.entry("farming_fortune", "Farming"), Map.entry("foraging_fortune", "Foraging"), Map.entry("mnf", "Fortune"), Map.entry("mns", "Mining Speed"));
    static final Map<String, String> GROUPS = Map.ofEntries(Map.entry("SWORD", "SWORD"), Map.entry("LONGSWORD", "SWORD"), Map.entry("BOW", "BOW"),
            Map.entry("SHORTBOW", "BOW"), Map.entry("HELMET", "ARMOR"), Map.entry("CHESTPLATE", "ARMOR"), Map.entry("LEGGINGS", "ARMOR"), Map.entry("BOOTS", "ARMOR"),
            Map.entry("NECKLACE", "EQUIPMENT"), Map.entry("CLOAK", "EQUIPMENT"), Map.entry("BELT", "EQUIPMENT"), Map.entry("GLOVES", "EQUIPMENT"),
            Map.entry("BRACELET", "EQUIPMENT"), Map.entry("AXE", "AXE"), Map.entry("HOE", "HOE"), Map.entry("PICKAXE", "PICKAXE"), Map.entry("DRILL", "PICKAXE"));
    static final List<String> RARITIES = List.of("COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC", "DIVINE");
    private static List<Reforge> all;

    private Reforges() { }

    private static String number(double n) { return n == Math.rint(n) ? "" + (long) n : "" + n; }

    static List<Reforge> all() {
        if (all != null) return all;
        List<Reforge> read = new ArrayList<>();
        try (var in = new BufferedReader(new InputStreamReader(Reforges.class.getResourceAsStream("/assets/paivapack/dados/reforges.txt"), StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null; ) {
                String[] parts = line.split("\t");
                Map<String, double[]> stats = new LinkedHashMap<>();
                for (int i = 2; i < parts.length; i++) {
                    int at = parts[i].indexOf('=');
                    String[] values = parts[i].substring(at + 1).split("/");
                    double[] each = new double[values.length];
                    for (int n = 0; n < values.length; n++) each[n] = Double.parseDouble(values[n]);
                    stats.put(parts[i].substring(0, at), each);
                }
                read.add(new Reforge(parts[0], parts[1], stats));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return all = read;
    }

    /** As que o ferreiro pode dar a este item; vazio se ele não aceita nenhuma. */
    public static List<Reforge> of(List<String> lore) {
        String kind = kind(lore);
        String[] words = kind.split(" ");
        String group = GROUPS.get(words[words.length - 1]);
        return group == null ? List.of() : all().stream().filter(r -> r.group.equals(group)).toList();
    }

    /** De 0, comum, a 6, divino. Os especiais usam os números do mítico, como diz a wiki. */
    public static int rarity(List<String> lore) {
        for (String word : kind(lore).split(" ")) {
            if (RARITIES.contains(word)) return RARITIES.indexOf(word);
            if (word.equals("SPECIAL")) return RARITIES.indexOf("MYTHIC");
        }
        return 0;
    }

    /** "LEGENDARY DUNGEON SWORD", sem as letras embaralhadas que o recombobulator põe em volta. */
    static String kind(List<String> lore) {
        for (String line : lore.reversed()) {
            String text = line.strip().replaceAll("^a | a$", "").strip();
            if (text.matches("(?:SHINY )?(?:VERY )?(?:COMMON|UNCOMMON|RARE|EPIC|LEGENDARY|MYTHIC|DIVINE|SPECIAL)(?: [A-Z ]+)?")) return text;
        }
        return "";
    }
}
