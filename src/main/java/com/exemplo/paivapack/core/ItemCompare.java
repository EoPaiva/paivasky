package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A diferença dos atributos entre dois itens. */
public final class ItemCompare {
    public record Change(String stat, double by, boolean percent) { }

    private static final Pattern STAT = Pattern.compile("([A-Z][A-Za-z ]{2,24}): ([+-]?\\d[\\d,]{0,15}(?:\\.\\d+)?)(%?).*");

    private ItemCompare() { }

    public static Map<String, Change> stats(List<String> lore) {
        Map<String, Change> stats = new LinkedHashMap<>();
        for (String line : lore) {
            Matcher m = STAT.matcher(line.strip());
            if (m.matches()) stats.putIfAbsent(m.group(1), new Change(m.group(1), Digits.real(m.group(2).replace(",", "").replace("+", "")), !m.group(3).isEmpty()));
        }
        return stats;
    }

    /** O que muda ao trocar o primeiro pelo segundo. */
    public static List<Change> changes(Map<String, Change> from, Map<String, Change> to) {
        Map<String, Change> all = new LinkedHashMap<>(to);
        from.forEach((stat, c) -> all.merge(stat, new Change(stat, -c.by, c.percent), (a, b) -> new Change(stat, a.by + b.by, a.percent)));
        List<Change> changes = new ArrayList<>();
        for (Change c : all.values()) if (Math.abs(c.by) > 0.001) changes.add(c);
        return changes;
    }
}
