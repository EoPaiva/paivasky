package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

/** Há quantos dias cada item guardado não sai do baú. Para cada código fica só o último dia em que esteve com o jogador. */
public final class Idle {
    /** @param coins o que todos juntos valem */
    public record Item(String id, long count, double coins, int days) { }

    private static final String KEY = "usado.";
    /** O que sumiu dos baús há mais tempo do que isto sai do caderno. */
    static final int FORGET = 120;
    private static final double WORTH_IT = 1_000_000;

    private Idle() { }

    public static void used(Notebook book, String id, long today) { if (book.get(KEY + id) != today) book.set(KEY + id, today); }

    /** O que está nos baús. Visto pela primeira vez, a conta começa hoje: antes disso não há como saber. */
    public static void stored(Notebook book, Collection<String> ids, long today) {
        for (String id : ids) if (!book.has(KEY + id)) book.set(KEY + id, today);
        book.under(KEY).forEach((id, day) -> { if (today - day > FORGET && !ids.contains(id)) book.remove(KEY + id); });
    }

    /** Do que vale mais ao que vale menos. */
    public static List<Item> list(Notebook book, Map<String, Long> have, ToDoubleFunction<String> price, long today, int least) {
        List<Item> all = new ArrayList<>();
        have.forEach((id, count) -> {
            if (!book.has(KEY + id)) return;
            long days = today - book.get(KEY + id);
            double coins = price.applyAsDouble(id) * count;
            if (days >= least && coins >= WORTH_IT) all.add(new Item(id, count, coins, (int) days));
        });
        all.sort(Comparator.comparingDouble(Item::coins).reversed().thenComparing(Item::id));
        return all;
    }

    public static double total(List<Item> all) { return all.stream().mapToDouble(Item::coins).sum(); }
}
