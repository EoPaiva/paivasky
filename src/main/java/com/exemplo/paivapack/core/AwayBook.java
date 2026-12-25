package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

/** O que o jogador tinha e quanto valia na última vez que jogou. */
public record AwayBook(long when, Map<String, Had> items) {
    public record Had(long count, double each) { }

    /** @param before e now são o preço de um */
    public record Move(String id, long count, double before, double now) {
        public double gain() { return count * (now - before); }

        public double part() { return now / before - 1; }
    }

    /** Menos do que isto não vale uma linha. */
    private static final double SMALL = 50_000;
    private static final double PART = 0.03;

    public String toText() {
        StringBuilder text = new StringBuilder("quando\t" + when + "\n");
        items.forEach((id, had) -> text.append(id).append('\t').append(had.count).append('\t').append(had.each).append('\n'));
        return text.toString();
    }

    /** @return nulo se o arquivo está vazio ou estragado */
    public static AwayBook fromText(String text) {
        long when = 0;
        Map<String, Had> items = new LinkedHashMap<>();
        for (String line : text.lines().toList()) {
            String[] p = line.split("\t");
            try {
                if (p.length == 2 && p[0].equals("quando")) when = Long.parseLong(p[1]);
                else if (p.length == 3) items.put(p[0], new Had(Long.parseLong(p[1]), Double.parseDouble(p[2])));
            } catch (NumberFormatException e) {
                // uma linha estragada não derruba as outras
            }
        }
        return when <= 0 ? null : new AwayBook(when, items);
    }

    /** O que mudou de preço de lá para cá, do que mais pesa ao que menos pesa. Quem ficou sem preço não entra. */
    public List<Move> moves(ToDoubleFunction<String> price) {
        List<Move> all = new ArrayList<>();
        items.forEach((id, had) -> {
            double now = price.applyAsDouble(id);
            if (now <= 0 || had.each <= 0) return;
            Move m = new Move(id, had.count, had.each, now);
            if (Math.abs(m.gain()) >= SMALL && Math.abs(m.part()) >= PART) all.add(m);
        });
        all.sort(Comparator.comparingDouble((Move m) -> Math.abs(m.gain())).reversed());
        return all;
    }

    /** Quanto tudo junto subiu ou caiu, também o que mudou pouco. */
    public double total(ToDoubleFunction<String> price) {
        return items.entrySet().stream().mapToDouble(e -> {
            double now = price.applyAsDouble(e.getKey());
            return now <= 0 || e.getValue().each <= 0 ? 0 : e.getValue().count * (now - e.getValue().each);
        }).sum();
    }
}
