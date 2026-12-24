package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O que entrou e saiu do inventário há pouco. Uma troca que se desfaz some sozinha. */
public final class PickupLog {
    public record Line(String name, long amount) { }

    private static final class Entry {
        long amount;
        long at;
    }

    private static final Pattern SACK = Pattern.compile("([+-][\\d,]+) (.+?)(?: \\([^)]*\\))?");
    private final long life;
    private final Map<String, Entry> entries = new LinkedHashMap<>();
    private Map<String, Integer> before;

    public PickupLog(long life) { this.life = life; }

    /** Esquece o inventário conhecido: o próximo vira o ponto de partida. */
    public void rebase() { before = null; }

    public void clear() {
        before = null;
        entries.clear();
    }

    public void look(Map<String, Integer> now, long time) {
        if (before != null) {
            Map<String, Integer> all = new HashMap<>(before);
            now.forEach(all::putIfAbsent);
            for (String name : all.keySet()) add(name, now.getOrDefault(name, 0) - before.getOrDefault(name, 0), time);
        }
        before = Map.copyOf(now);
    }

    public void add(String name, long change, long time) {
        if (change == 0) return;
        Entry e = entries.computeIfAbsent(name, n -> new Entry());
        e.amount += change;
        e.at = time;
    }

    /** O texto que aparece ao passar o mouse no aviso dos sacks. */
    public static List<Line> sack(String hover) {
        List<Line> all = new ArrayList<>();
        for (String line : hover.split("\n")) {
            Matcher m = SACK.matcher(line.strip());
            if (m.matches()) all.add(new Line(m.group(2), Digits.large(m.group(1).substring(1)) * (m.group(1).startsWith("-") ? -1 : 1)));
        }
        return all;
    }

    /** Do mais novo ao mais antigo. */
    public List<Line> lines(long time) {
        entries.values().removeIf(e -> time - e.at > life);
        List<Line> lines = new ArrayList<>();
        entries.entrySet().stream().sorted((a, b) -> Long.compare(b.getValue().at, a.getValue().at))
                .forEach(e -> { if (e.getValue().amount != 0) lines.add(new Line(e.getKey(), e.getValue().amount)); });
        return lines;
    }
}
