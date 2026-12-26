package com.exemplo.paivapack.core;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Os prêmios que o jogo escreve em várias linhas do chat: o corpo de um Mineshaft e a escavação de um fóssil. */
public final class LootText {
    public static final String EXCAVATION = "Excavation";

    /** @param kind Lapis, Umber, Tungsten, Vanguard ou {@link #EXCAVATION} @param saved a chave não foi gasta */
    public record Loot(String kind, Map<String, Integer> items, boolean saved) { }

    private static final Pattern CORPSE = Pattern.compile("([A-Z]+) CORPSE LOOT!");
    private String kind = "";
    private Map<String, Integer> items = new LinkedHashMap<>();
    private boolean saved;

    /** Lê uma linha do chat. @return o prêmio inteiro, quando esta é a última linha dele, ou nulo */
    public Loot read(String line) {
        String text = line.strip();
        if (text.startsWith("LUCKY! Your Resourceful perk saved your key")) {
            saved = true;
            return null;
        }
        if (text.equals("You didn't find anything. Maybe next time!")) return new Loot(EXCAVATION, Map.of(), false);
        Matcher corpse = CORPSE.matcher(text);
        if (line.startsWith("  ") && (corpse.matches() || text.equals("EXCAVATION COMPLETE"))) {
            kind = corpse.matches() ? corpse.group(1).charAt(0) + corpse.group(1).substring(1).toLowerCase(java.util.Locale.ROOT) : EXCAVATION;
            items = new LinkedHashMap<>();
            return null;
        }
        if (kind.isEmpty()) return null;
        if (text.startsWith("▬")) {
            Loot all = new Loot(kind, items, saved);
            clear();
            return all;
        }
        Map.Entry<String, Integer> item = MiningText.loot(line);
        if (item != null) items.merge(item.getKey(), item.getValue(), Integer::sum);
        return null;
    }

    public void clear() {
        kind = "";
        items = new LinkedHashMap<>();
        saved = false;
    }
}
