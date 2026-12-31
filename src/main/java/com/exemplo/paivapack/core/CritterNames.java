package com.exemplo.paivapack.core;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Troca o nome das criaturas pelos que o jogador deu, só no que aparece na tela. */
public final class CritterNames {
    private static Map<String, String> made = Map.of();
    private static Pattern any;

    private CritterNames() { }

    /** O nome que aparece na tela. O do jogo continua valendo em tudo que é contado, guardado ou enviado. */
    public static String called(Map<String, String> names, String critter) { return names.getOrDefault(critter, critter); }

    public static void call(Map<String, String> names, String critter, String name) {
        if (SafariList.named(critter) == null) return;
        String clean = SafariStyle.clean(name, SafariStyle.NAME);
        if (clean.isEmpty() || clean.equals(critter)) names.remove(critter);
        else names.put(critter, clean);
    }

    /** De um arquivo mexido à mão, só o que existe. */
    static Map<String, String> fixed(Map<String, String> from) {
        Map<String, String> all = new LinkedHashMap<>();
        if (from != null) from.forEach((k, v) -> { if (k != null) call(all, k, v); });
        return all;
    }

    private static Pattern pattern(Map<String, String> names) {
        if (!names.equals(made)) {
            made = Map.copyOf(names);
            any = made.isEmpty() ? null : Pattern.compile("(?<!\\w)(?:" + made.keySet().stream().sorted((a, b) -> b.length() - a.length()).map(Pattern::quote).collect(java.util.stream.Collectors.joining("|")) + ")(?!\\w)");
        }
        return any;
    }

    public static boolean has(Map<String, String> names, String text) { return !names.isEmpty() && pattern(names).matcher(text).find(); }

    public static String swap(Map<String, String> names, String text) {
        return names.isEmpty() ? text : pattern(names).matcher(text).replaceAll(m -> Matcher.quoteReplacement(names.get(m.group())));
    }
}
