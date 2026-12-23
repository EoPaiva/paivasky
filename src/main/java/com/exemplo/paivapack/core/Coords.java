package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Uma coordenada escrita no chat e onde ela está no texto. */
public record Coords(int x, int y, int z, int start, int end) {
    private static final String N = "(-?\\d{1,5})(?:\\.\\d+)?";
    private static final Pattern LABELED = Pattern.compile("(?i)\\bx: ?" + N + ",? *y: ?" + N + ",? *z: ?" + N);
    private static final Pattern PLAIN = Pattern.compile("(?<![\\w.,:/-])" + N + ",? +" + N + ",? +" + N + "(?![\\w.,:/%])");
    private static final Pattern GROUP = Pattern.compile("(?:Party|Co-op) > (?:\\[[^]]+] )?(\\w{1,16})[^:]*: (.*)");

    /** Todas as coordenadas da mensagem, na ordem em que aparecem. */
    public static List<Coords> find(String text) {
        List<Coords> labeled = all(LABELED, text, 0);
        if (!labeled.isEmpty()) return labeled;
        int message = text.indexOf(": "); // três números soltos só contam na fala de alguém
        return message < 0 ? List.of() : all(PLAIN, text, message + 1);
    }

    private static List<Coords> all(Pattern pattern, String text, int from) {
        List<Coords> found = new ArrayList<>();
        Matcher m = pattern.matcher(text);
        while (m.find(from)) {
            int y = Digits.whole(m.group(2));
            if (y >= -64 && y <= 320) {
                found.add(new Coords(Digits.whole(m.group(1)), y, Digits.whole(m.group(3)), m.start(), m.end()));
            }
            from = m.end();
        }
        return found;
    }

    /** Quem mandou a coordenada no grupo ou no co-op; nulo se não for o caso. */
    public static String sharedBy(String text) {
        Matcher m = GROUP.matcher(text);
        return m.matches() && LABELED.matcher(m.group(2)).find() ? m.group(1) : null;
    }

    /** O que vem depois de uma barra, como em "x: 1, y: 2, z: 3 | Boss de slayer". */
    public String note(String text) {
        String rest = text.substring(end).strip();
        return rest.startsWith("|") ? rest.substring(1).strip() : "";
    }

    public static String format(int x, int y, int z) { return "x: " + x + ", y: " + y + ", z: " + z; }
}
