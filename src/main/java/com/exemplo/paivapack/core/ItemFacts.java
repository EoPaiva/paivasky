package com.exemplo.paivapack.core;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Fatos que o item guarda e a descrição dele não mostra. */
public final class ItemFacts {
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    /** Itens antigos guardam a data escrita, no jeito americano. */
    private static final Pattern OLD = Pattern.compile("(\\d{1,2})/(\\d{1,2})/(\\d{2}) .*");
    /** Master Mode dá, um a um, os números dos andares de cima do modo normal. */
    private static final String[] FLOORS = {"E", "F1", "F2", "F3", "F4/M1", "F5/M2", "F6/M3", "F7/M4", "M5", "M6", "M7"};

    private ItemFacts() { }

    /** @param boost de 0 a 50 @param tier o andar de onde veio, como o item guarda; negativo se ele não diz */
    public static String quality(int boost, int tier) {
        return boost + "/50" + (tier < 0 || tier >= FLOORS.length ? "" : " " + FLOORS[tier]);
    }

    /** Nulo se o item não diz. */
    public static String date(String text, long millis) {
        if (millis > 0) return DAY.format(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC));
        Matcher m = OLD.matcher(text);
        if (!m.matches()) return null;
        try {
            return DAY.format(LocalDate.of(2000 + Digits.whole(m.group(3)), Digits.whole(m.group(1)), Digits.whole(m.group(2))));
        } catch (java.time.DateTimeException e) {
            return null;
        }
    }
}
