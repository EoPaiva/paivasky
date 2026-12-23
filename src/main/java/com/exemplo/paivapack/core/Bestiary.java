package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** As famílias do bestiário que o Tab mostra e quanto se ganhou nesta sessão. */
public final class Bestiary {
    /** @param goal zero quando já está no máximo */
    public record Family(String name, long kills, long goal) { }

    private static final Pattern LINE = Pattern.compile("(.+ (?:\\d+|[IVXL]+)): (?:([\\d,.]+)/([\\d,.]+)|MAX)");

    private final Map<String, Long> last = new HashMap<>();
    private final Map<String, Long> gained = new HashMap<>();
    private List<Family> families = List.of();

    public void read(List<String> lines) {
        List<Family> now = new ArrayList<>();
        for (String line : lines) {
            Matcher m = LINE.matcher(line.strip());
            if (!m.matches()) continue;
            Family f = new Family(m.group(1), m.group(2) == null ? 0 : number(m.group(2)), m.group(3) == null ? 0 : number(m.group(3)));
            now.add(f);
            if (f.goal == 0) continue;
            Long before = last.put(kind(f.name), f.kills);
            if (before != null && f.kills > before) gained.merge(kind(f.name), f.kills - before, Long::sum);
        }
        families = now;
    }

    public List<Family> families() { return families; }

    public long gained(String name) { return gained.getOrDefault(kind(name), 0L); }

    /** Sem o nível, que muda no meio da sessão. */
    private static String kind(String name) { return name.substring(0, name.lastIndexOf(' ')); }

    private static long number(String text) { return Digits.large(text.replaceAll("[,.]", "")); }
}
