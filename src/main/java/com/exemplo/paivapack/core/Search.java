package com.exemplo.paivapack.core;

import java.text.Normalizer;
import java.util.Locale;

/** Compara o que foi digitado com o nome do item. */
public final class Search {
    private Search() { }

    public static boolean isEmpty(String query) { return query.isBlank(); }

    /** Todas as palavras digitadas precisam aparecer no nome, em qualquer ordem. */
    public static boolean matches(String itemName, String query) {
        String name = simple(itemName);
        for (String word : simple(query).split("\\s+")) if (!name.contains(word)) return false;
        return true;
    }

    private static String simple(String text) {
        return Normalizer.normalize(text.replaceAll("§.", ""), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).strip();
    }
}
