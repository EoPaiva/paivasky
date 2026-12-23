package com.exemplo.paivapack.core;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** "10m pegar minions", "1h30m" ou "45s café". */
public final class Reminders {
    /** @param after em milissegundos */
    public record Asked(long after, String text) { }

    private static final Pattern ASK = Pattern.compile("(?:(\\d{1,3})d)?(?:(\\d{1,3})h)?(?:(\\d{1,4})(?:m|min))?(?:(\\d{1,5})s)?(?: (.*))?");
    private static final long LONGEST = 30L * 24 * 3600_000;

    private Reminders() { }

    /** Nulo se o tempo não dá para entender. */
    public static Asked read(String text) {
        Matcher m = ASK.matcher(text.strip());
        if (!m.matches()) return null;
        long seconds = number(m, 1) * 86400 + number(m, 2) * 3600 + number(m, 3) * 60 + number(m, 4);
        if (seconds <= 0 || seconds * 1000 > LONGEST) return null;
        return new Asked(seconds * 1000, m.group(5) == null ? "" : m.group(5).strip());
    }

    private static long number(Matcher m, int group) { return m.group(group) == null ? 0 : Digits.whole(m.group(group)); }
}
