package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.HashSet;
import java.util.Set;

/**
 * Vale usar uma Kismet Feather? Ela sorteia o mesmo baú de novo, uma vez por corrida, e o que estava nele se perde.
 * A resposta vem dos baús que o próprio jogador já viu naquele andar.
 */
public final class Reroll {
    /** @param average quanto um baú destes costuma render, contando zero quando não compensa abrir
     *  @param gain o que se ganha, em média, ao usar a pena agora */
    public record Advice(double average, long seen, double gain) {
        /** Um baú que rende menos que isto vale sortear de novo. */
        public double line(double feather) { return Math.max(0, average - feather); }
    }

    private static final String KEY = "sorteio.";
    private static final List<String> CHESTS = List.of("Wood", "Gold", "Diamond", "Emerald", "Obsidian", "Bedrock");
    private static final List<String> FLOORS = List.of("M7", "M6", "M5", "M4", "M3", "M2", "M1", "F7", "F6", "F5", "F4", "F3", "F2", "F1", "E");
    /** Com menos baús do que isto a média é sorte. */
    public static final int ENOUGH = 10;
    /** Os baús já contados desde que o jogo abriu: o mesmo menu é aberto várias vezes. */
    private final Set<String> counted = new HashSet<>();

    private static String key(String floor, String chest) { return KEY + floor + "." + chest.replace(" Chest", "").strip() + "."; }

    /** @param contents o que o baú tem, para não contar o mesmo duas vezes */
    public void saw(Notebook book, String floor, String chest, String contents, double profit) {
        if (floor == null || floor.isEmpty() || contents.isEmpty() || !counted.add(key(floor, chest) + contents)) return;
        book.add(key(floor, chest) + "vistos", 1);
        book.add(key(floor, chest) + "soma", Math.round(Math.max(0, profit)));
        book.add(key(floor, chest) + "medidos", 1);
        if (profit > 0) book.add(key(floor, chest) + "pagos", 1);
        if (profit > book.get(key(floor, chest) + "maior")) book.set(key(floor, chest) + "maior", Math.round(profit));
    }

    public static long seen(Notebook book, String floor, String chest) { return book.get(key(floor, chest) + "vistos"); }

    /** O que um tipo de baú já deu ao jogador em um andar. @param paid de 0 a 1, quantos valeram o preço; negativo se não se sabe */
    public record Story(String chest, long seen, double average, double paid, double best) { }

    /** Os tipos de baú já vistos em um andar, do que mais rende ao que menos rende. */
    public static List<Story> stories(Notebook book, String floor) {
        List<Story> all = new ArrayList<>();
        for (String chest : CHESTS) {
            long seen = seen(book, floor, chest);
            if (seen == 0) continue;
            String key = key(floor, chest);
            long measured = book.get(key + "medidos");
            all.add(new Story(chest, seen, (double) book.get(key + "soma") / seen, measured == 0 ? -1 : (double) book.get(key + "pagos") / measured, book.get(key + "maior")));
        }
        all.sort(Comparator.comparingDouble(Story::average).reversed());
        return all;
    }

    /** Os andares em que algum baú já foi visto. */
    public static List<String> floors(Notebook book) {
        return FLOORS.stream().filter(f -> CHESTS.stream().anyMatch(c -> seen(book, f, c) > 0)).toList();
    }

    /** Nulo enquanto não há baús suficientes. */
    public static Advice advice(Notebook book, String floor, String chest, double profit, double feather) {
        long seen = seen(book, floor, chest);
        if (seen < ENOUGH || feather <= 0) return null;
        double average = (double) book.get(key(floor, chest) + "soma") / seen;
        return new Advice(average, seen, average - Math.max(0, profit) - feather);
    }
}
