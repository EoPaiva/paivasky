package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O que a lista do Tab diz. Título de seção não tem espaço na frente; o conteúdo dela tem. */
public final class TabInfo {
    public record Commission(String name, double progress) {
        public boolean done() { return progress >= 1; }
    }

    /** @param left vazio quando está pronto */
    public record Forge(String item, String left) { }

    public static final TabInfo EMPTY = parse(List.of());
    private static final Pattern PAIR = Pattern.compile("([^:]+): (.+)");
    private static final Pattern PERCENT = Pattern.compile("([\\d.]+)%");
    private static final Pattern FORGE = Pattern.compile("\\d+\\) ([^:]+): (.+)");

    private final Map<String, List<String>> sections = new HashMap<>();
    private final Map<String, String> values = new HashMap<>();
    private final List<String> lines = new ArrayList<>();

    public static TabInfo parse(List<String> lines) {
        TabInfo tab = new TabInfo();
        List<String> section = new ArrayList<>();
        for (String line : lines) {
            String text = line.strip();
            if (text.isEmpty() || text.equals("Info")) continue; // o cabeçalho de cada coluna pode cair no meio de uma seção
            tab.lines.add(text);
            Matcher pair = PAIR.matcher(text);
            if (pair.matches()) tab.values.putIfAbsent(pair.group(1), pair.group(2).strip());
            if (line.startsWith(" ")) {
                section.add(text);
            } else {
                section = new ArrayList<>();
                tab.sections.putIfAbsent(text.replaceFirst(":.*", ""), section);
            }
        }
        return tab;
    }

    /** Todas as linhas com texto, sem os espaços das pontas. */
    public List<String> lines() { return lines; }

    public List<String> section(String title) { return sections.getOrDefault(title, List.of()); }

    /** O valor da primeira linha "nome: valor", ou nulo. */
    public String value(String name) { return values.get(name); }

    public String area() {
        String area = value("Area");
        if (area == null) area = value("Dungeon");
        return area == null ? "" : Islands.name(area);
    }

    public List<Commission> commissions() {
        List<Commission> list = new ArrayList<>();
        for (String line : section("Commissions")) {
            Matcher m = PAIR.matcher(line);
            if (!m.matches()) continue;
            Matcher percent = PERCENT.matcher(m.group(2));
            if (percent.find()) list.add(new Commission(m.group(1), Math.round(Digits.real(percent.group(1)) * 10) / 1000.0));
            else if (m.group(2).startsWith("DONE")) list.add(new Commission(m.group(1), 1));
        }
        return list;
    }

    public Map<String, Long> powder() {
        Map<String, Long> all = new LinkedHashMap<>();
        for (String line : section("Powders")) {
            Matcher m = PAIR.matcher(line);
            if (m.matches() && m.group(2).matches("[\\d,]{1,18}")) all.put(m.group(1), Digits.large(m.group(2)));
        }
        return all;
    }

    /** Quantas forjas estão vazias, ou -1 quando o Tab não mostra as forjas. */
    public int emptyForges() {
        List<String> all = section("Forges");
        return all.isEmpty() ? -1 : (int) all.stream().filter(l -> l.endsWith(") EMPTY")).count();
    }

    public List<Forge> forges() {
        List<Forge> list = new ArrayList<>();
        for (String line : section("Forges")) {
            Matcher m = FORGE.matcher(line);
            if (m.matches()) list.add(new Forge(m.group(1), m.group(2).startsWith("Ready") ? "" : m.group(2)));
        }
        return list;
    }

    public record Corpse(String name, boolean looted) { }

    /** Os corpos do Mineshaft. Pode haver mais de um do mesmo tipo. */
    public List<Corpse> corpses() {
        List<Corpse> all = new ArrayList<>();
        for (String line : section("Frozen Corpses")) {
            Matcher m = PAIR.matcher(line);
            if (m.matches()) all.add(new Corpse(m.group(1), m.group(2).equals("LOOTED")));
        }
        return all;
    }
}
