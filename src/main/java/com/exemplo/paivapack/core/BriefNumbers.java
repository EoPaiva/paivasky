package com.exemplo.paivapack.core;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Encurta os números grandes de um texto: 1.234.567 vira 1.2M. Horas, frações, coordenadas e o que já está curto não mudam. */
public final class BriefNumbers {
    private static final Pattern WHOLE = Pattern.compile("(?<![\\d.,:/#A-Za-z-])(\\d{1,3}(?:[.,]\\d{3})+|\\d{5,15})(?![\\d:/A-Za-z]|[.,]\\d)");
    private static final long LEAST = 10_000;

    private BriefNumbers() { }

    public static String of(String text) {
        if (text.length() < 5) return text;
        Matcher m = WHOLE.matcher(text);
        StringBuilder all = null;
        while (m.find()) {
            String digits = m.group(1).replaceAll("[.,]", "");
            if (digits.length() > 15 || Long.parseLong(digits) < LEAST) continue;
            if (all == null) all = new StringBuilder();
            m.appendReplacement(all, SkyTime.number(Long.parseLong(digits)));
        }
        return all == null ? text : m.appendTail(all).toString();
    }
}
