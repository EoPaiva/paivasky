package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Quem joga de quê antes de a dungeon começar. */
public final class Lineup {
    private static final List<String> CLASSES = List.of("Tank", "Healer", "Mage", "Berserk", "Archer");
    private static final int FULL = 5;
    private static final Pattern READY = Pattern.compile("(?:\\[[^]]+] )?(\\w{1,16}) is now ready!");

    private Lineup() { }

    /** Os jogadores de cada classe, na mesma ordem sempre. As que ninguém escolheu só entram com o grupo completo. */
    public static Map<String, List<String>> of(Map<String, String> players) {
        Map<String, List<String>> all = new LinkedHashMap<>();
        for (String role : CLASSES) {
            List<String> who = new ArrayList<>();
            players.forEach((name, its) -> { if (its.equals(role)) who.add(name); });
            if (!who.isEmpty() || players.size() >= FULL) all.put(role, who);
        }
        return all;
    }

    /** "2 Mage: Ana e Bia. Falta Healer", ou nulo se está tudo certo. */
    public static String problem(Map<String, String> players) {
        List<String> parts = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        of(players).forEach((role, who) -> {
            if (who.isEmpty()) missing.add(role);
            else if (who.size() > 1) parts.add(who.size() + " " + role + ": " + Words.and(who));
        });
        if (!missing.isEmpty()) parts.add(t("Falta ", "Missing ") + Words.and(missing));
        return parts.isEmpty() ? null : String.join(". ", parts);
    }

    /** Quem ficou pronto, ou nulo. */
    public static String ready(String message) {
        Matcher m = READY.matcher(message.strip());
        return m.matches() ? m.group(1) : null;
    }
}
