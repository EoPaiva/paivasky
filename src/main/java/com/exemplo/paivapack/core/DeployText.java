package com.exemplo.paivapack.core;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Orbes, lanternas, totens e sinalizadores: o que o jogo escreve em cima deles. */
public final class DeployText {
    /** @param range até onde ele faz efeito, em blocos */
    public record Thing(String name, int seconds, int range) { }

    private static final Map<String, Integer> RANGES = Map.ofEntries(Map.entry("Radiant", 18), Map.entry("Mana Flux", 18), Map.entry("Overflux", 18),
            Map.entry("Plasmaflux", 20), Map.entry("Golemheart Lantern", 30), Map.entry("Mithril Lantern", 30), Map.entry("Titanium Lantern", 30),
            Map.entry("Glacite Lantern", 30), Map.entry("Will-o'-wisp", 30), Map.entry("Black Hole", 20), Map.entry("Umberella", 30));
    private static final Map<String, String> FLARES = Map.of("WARNING_FLARE", "Warning Flare", "ALERT_FLARE", "Alert Flare", "SOS_FLARE", "SOS Flare");
    private static final Pattern THING = Pattern.compile("(.+) (\\d+)s");
    private static final Pattern LEFT = Pattern.compile("Remaining: (?:(\\d+)m )?(\\d+)s");

    private DeployText() { }

    public static Thing read(String name) {
        Matcher m = THING.matcher(name.strip());
        if (!m.matches() || !RANGES.containsKey(m.group(1))) return null;
        return new Thing(m.group(1), Digits.whole(m.group(2)), RANGES.get(m.group(1)));
    }

    /** Os segundos que faltam para o totem, ou -1. */
    public static int totem(String name) {
        Matcher m = LEFT.matcher(name.strip());
        return m.matches() ? (m.group(1) == null ? 0 : Digits.whole(m.group(1)) * 60) + Digits.whole(m.group(2)) : -1;
    }

    /** O nome do sinalizador deste item, ou nulo. */
    public static String flare(String id) { return FLARES.get(id); }
}
