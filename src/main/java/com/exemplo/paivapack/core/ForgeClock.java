package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Guarda quando cada forja acaba, para avisar em qualquer ilha. A lista do Tab só aparece nas minas. */
public final class ForgeClock {
    private static final String KEY = "forja.";
    /** O Tab esconde os segundos: a hora certa fica até um minuto depois da que ele mostra. */
    private static final long HIDDEN = 60_000;
    private static final long SAME = 180_000;
    /** Pronto, e o jogador já sabe. */
    private static final long TOLD = 1;

    private ForgeClock() { }

    public static void read(Notebook book, List<TabInfo.Forge> forges, long now) {
        if (forges.isEmpty()) return; // fora das minas
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < forges.size(); i++) {
            TabInfo.Forge f = forges.get(i);
            String key = KEY + i + "." + f.item();
            long before = book.get(key);
            if (f.left().isEmpty()) {
                if (before == 0) book.set(key, TOLD);
                else if (before > now) book.set(key, now);
            } else {
                Reminders.Asked left = Reminders.read(f.left().replace(" ", ""));
                if (left == null) continue;
                long end = now + left.after() + (f.left().endsWith("s") ? 0 : HIDDEN);
                if (before <= TOLD || Math.abs(before - end) > SAME || end < before) book.set(key, end);
            }
            seen.add(key);
        }
        for (String key : book.under(KEY).keySet()) if (!seen.contains(KEY + key)) book.remove(KEY + key);
    }

    /** O que acabou desde a última pergunta. */
    public static List<String> done(Notebook book, long now) {
        List<String> done = new ArrayList<>();
        for (Map.Entry<String, Long> e : book.under(KEY).entrySet()) {
            if (e.getValue() <= TOLD || e.getValue() > now) continue;
            book.set(KEY + e.getKey(), TOLD);
            done.add(item(e.getKey()));
        }
        return done;
    }

    /** Cada forja e quando ela acaba; quem já acabou tem uma hora que passou. */
    public static List<Map.Entry<String, Long>> all(Notebook book) {
        return book.under(KEY).entrySet().stream().map(e -> Map.entry(item(e.getKey()), e.getValue())).toList();
    }

    private static String item(String key) { return key.substring(key.indexOf('.') + 1); }
}
