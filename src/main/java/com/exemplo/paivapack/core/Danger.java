package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Onde o jogador costuma morrer, e quem mais mata em cada lugar. */
public final class Danger {
    /** @param by quem mais matou, ou "" se ninguém se repetiu */
    public record Place(String name, long deaths, String by) { }

    private static final String KEY = "perigo.";
    /** Uma morte só é azar. */
    private static final int PATTERN = 2;

    private Danger() { }

    /** @param by o mob, ou "" se não foi um */
    public static void died(Notebook book, String place, String by) {
        if (!place.isBlank()) book.add(KEY + place.replace('|', ' ') + "|" + by, 1);
    }

    /** Do lugar onde mais morreu ao que menos. */
    public static List<Place> places(Notebook book) {
        Map<String, Map<String, Long>> all = new HashMap<>();
        book.under(KEY).forEach((key, count) -> {
            int bar = key.indexOf('|');
            if (bar > 0) all.computeIfAbsent(key.substring(0, bar), k -> new HashMap<>()).put(key.substring(bar + 1), count);
        });
        List<Place> places = new ArrayList<>();
        all.forEach((name, killers) -> places.add(new Place(name, killers.values().stream().mapToLong(Long::longValue).sum(),
                killers.entrySet().stream().filter(e -> !e.getKey().isEmpty() && e.getValue() >= PATTERN)
                        .max(Map.Entry.<String, Long>comparingByValue().thenComparing(Map.Entry.comparingByKey())).map(Map.Entry::getKey).orElse(""))));
        places.sort(Comparator.comparingLong(Place::deaths).reversed().thenComparing(Place::name));
        return places;
    }

    /** O que dizer a quem entra, ou nulo se não há um padrão. */
    public static String warning(Notebook book, String place) {
        Place here = places(book).stream().filter(p -> p.name.equals(place)).findFirst().orElse(null);
        if (here == null || here.deaths < PATTERN) return null;
        return t("Você já morreu " + here.deaths + " vezes aqui.", "You have died here " + here.deaths + " times.") + (here.by.isEmpty() ? "" : t(" Quem mais mata: ", " Deadliest: ") + here.by);
    }
}
