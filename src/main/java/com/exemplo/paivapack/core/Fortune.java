package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;

/** Quanto o jogador tinha em cada dia: moedas e itens. */
public final class Fortune {
    public record Day(long day, double coins, double items) {
        public double total() { return coins + items; }
    }

    static final int KEPT = 365;
    private static final String KEY = "patrimonio.";

    private Fortune() { }

    /** Vale a última olhada do dia. */
    public static void note(Notebook book, long day, double coins, double items) {
        if (coins + items <= 0) return;
        book.set(KEY + day + ".moedas", Math.round(coins));
        book.set(KEY + day + ".itens", Math.round(items));
        for (String key : book.under(KEY).keySet()) if (Digits.large(key.substring(0, key.indexOf('.'))) < day - KEPT) book.remove(KEY + key);
    }

    /** Do mais antigo ao mais novo, só os dias em que o jogador entrou. */
    public static List<Day> days(Notebook book, long today, int span) {
        List<Day> all = new ArrayList<>();
        for (long day = today - span + 1; day <= today; day++) {
            String key = KEY + day;
            if (book.has(key + ".moedas")) all.add(new Day(day, book.get(key + ".moedas"), book.get(key + ".itens")));
        }
        return all;
    }

    public static double change(List<Day> days) { return days.size() < 2 ? 0 : days.getLast().total() - days.getFirst().total(); }
}
