package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Algo que o Hypixel mudou em um item, visto ao comparar a lista de itens de hoje com a que estava guardada. @param from vazio quando é novo; @param to vazio quando saiu */
public record ItemChange(long day, String id, String name, String what, String from, String to) {
    public static final String NEW = "novo";
    private static final String NPC = "npc";
    private static final String TIER = "raridade";
    private static final int KEPT_DAYS = 45;
    private static final int KEPT = 400;

    public static List<ItemChange> between(Catalog old, Catalog now, long day) {
        List<ItemChange> all = new ArrayList<>();
        for (Catalog.Entry e : now.entries()) {
            Catalog.Entry was = old.get(e.id());
            if (was == null) {
                all.add(new ItemChange(day, e.id(), e.name(), NEW, "", ""));
                continue;
            }
            if (was.npc() != e.npc()) all.add(new ItemChange(day, e.id(), e.name(), NPC, number(was.npc()), number(e.npc())));
            if (!was.tier().equals(e.tier())) all.add(new ItemChange(day, e.id(), e.name(), TIER, was.tier(), e.tier()));
            Map<String, String> before = stats(was.stats());
            Map<String, String> after = stats(e.stats());
            after.forEach((stat, n) -> { if (!n.equals(before.get(stat))) all.add(new ItemChange(day, e.id(), e.name(), stat, before.getOrDefault(stat, ""), n)); });
            before.forEach((stat, n) -> { if (!after.containsKey(stat)) all.add(new ItemChange(day, e.id(), e.name(), stat, n, "")); });
        }
        return all;
    }

    private static String number(double n) { return n <= 0 ? "" : n == Math.rint(n) ? "" + (long) n : "" + n; }

    private static Map<String, String> stats(String text) {
        Map<String, String> all = new LinkedHashMap<>();
        for (String part : text.split(";")) {
            int split = part.indexOf('=');
            if (split > 0) all.put(part.substring(0, split), part.substring(split + 1));
        }
        return all;
    }

    /** O que mudou, em palavras. */
    public String title() {
        return switch (what) {
            case NEW -> t("Item novo", "New item");
            case NPC -> t("O NPC paga", "NPC pays");
            case TIER -> t("Raridade", "Rarity");
            default -> ItemNames.of(what);
        };
    }

    public String value() {
        if (what.equals(NEW)) return "";
        String none = t("nada", "nothing");
        return shown(from, none) + t(" para ", " to ") + shown(to, none);
    }

    private String shown(String value, String none) {
        if (value.isEmpty()) return none;
        if (what.equals(TIER)) return ItemNames.of(value);
        return value.matches("\\d+(?:\\.\\d+)?") ? Prices.format(Double.parseDouble(value)) : value;
    }

    /** 1 quando ficou melhor, -1 pior, 0 quando não dá para dizer. */
    public int better() {
        if (what.equals(NEW) || what.equals(TIER)) return 0;
        try {
            return Double.compare(to.isEmpty() ? 0 : Double.parseDouble(to), from.isEmpty() ? 0 : Double.parseDouble(from));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static String toText(List<ItemChange> all) {
        StringBuilder text = new StringBuilder();
        for (ItemChange c : all) text.append(String.join("\t", "" + c.day, c.id, c.name, c.what, c.from, c.to)).append('\n');
        return text.toString();
    }

    public static List<ItemChange> fromText(String text) {
        List<ItemChange> all = new ArrayList<>();
        for (String line : text.lines().toList()) {
            String[] p = line.split("\t", -1);
            if (p.length == 6 && p[0].matches("\\d{1,9}")) all.add(new ItemChange(Long.parseLong(p[0]), p[1], p[2], p[3], p[4], p[5]));
        }
        return all;
    }

    /** As novas na frente, sem deixar a lista crescer para sempre. */
    public static List<ItemChange> join(List<ItemChange> fresh, List<ItemChange> kept, long today) {
        List<ItemChange> all = new ArrayList<>(fresh);
        all.addAll(kept);
        return all.stream().filter(c -> today - c.day <= KEPT_DAYS).limit(KEPT).toList();
    }
}
