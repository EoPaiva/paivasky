package com.exemplo.paivapack.core;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O lucro dos baús de cada andar da dungeon. Só contam as corridas em que o jogador abriu algum baú. */
public final class FloorMoney {
    private static final String KEY = "baus.";
    private static final String RUNS = KEY + "vezes.";
    private static final Pattern FLOOR = Pattern.compile("Floor ([IV]+)");
    private static final Map<String, Integer> ROMAN = Map.of("I", 1, "II", 2, "III", 3, "IV", 4, "V", 5, "VI", 6, "VII", 7);

    private FloorMoney() { }

    /** O andar de uma corrida no menu do Croesus, como "F7" ou "M5". Nulo se não é uma corrida. */
    public static String floor(String name, List<String> lore) {
        for (String line : lore) {
            Matcher m = FLOOR.matcher(line.strip());
            Integer number = m.matches() ? ROMAN.get(m.group(1)) : null;
            if (number != null) return (name.contains("Master") ? "M" : "F") + number;
        }
        return null;
    }

    /** Nenhum baú dessa corrida foi aberto ainda. */
    public static boolean unopened(List<String> lore) { return lore.stream().anyMatch(l -> l.strip().equals("No chests opened yet!")); }

    /** @param first se é o primeiro baú dessa corrida */
    public static void add(Notebook book, String floor, double coins, boolean first) {
        book.add(KEY + floor, Math.round(coins));
        if (first) book.add(RUNS + floor, 1);
    }

    public static long runs(Notebook book, String floor) { return book.get(RUNS + floor); }

    /** O lucro médio por corrida, ou zero se nenhuma foi contada. */
    public static double each(Notebook book, String floor) {
        long runs = runs(book, floor);
        return runs == 0 ? 0 : (double) book.get(KEY + floor) / runs;
    }
}
