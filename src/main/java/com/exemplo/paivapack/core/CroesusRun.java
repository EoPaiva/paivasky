package com.exemplo.paivapack.core;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Uma corrida guardada no Croesus. O menu diz o andar, os pontos e há quanto tempo ela acabou, e com isso dá para achar a mesma corrida no histórico.
 * O formato das linhas foi conferido no Dungeon Run Tracker (MIT).
 * @param floor como "F7", "M5" ou "K5"
 * @param score zero se o menu não diz
 * @param from o começo do minuto, da hora ou do dia em que ela acabou; zero se o menu não diz
 */
public record CroesusRun(String floor, int score, long from, long to, boolean unopened) {
    private static final Pattern FLOOR = Pattern.compile("Floor ([IV]+)\\b");
    private static final Pattern TIER = Pattern.compile("\\b(Basic|Hot|Burning|Fiery|Infernal) Tier\\b");
    private static final Pattern SCORE = Pattern.compile("Score: (\\d+)\\b.*");
    private static final Pattern AGO = Pattern.compile("Completed: (\\d+|an?) (sec|min|hour|day)\\w* ago");
    private static final Map<String, Integer> ROMAN = Map.of("I", 1, "II", 2, "III", 3, "IV", 4, "V", 5, "VI", 6, "VII", 7);
    private static final List<String> TIERS = List.of("Basic", "Hot", "Burning", "Fiery", "Infernal");
    private static final Map<String, Long> UNITS = Map.of("sec", 1000L, "min", 60_000L, "hour", 3_600_000L, "day", 86_400_000L);
    /** O relógio do servidor não é o daqui. */
    private static final long SLACK = 90_000;

    /** @return nulo se não é uma corrida */
    public static CroesusRun read(String name, List<String> lore, long now) {
        String floor = floor(name, name);
        int score = 0;
        long from = 0;
        long to = 0;
        for (String line : lore) {
            String text = line.strip();
            if (floor == null) floor = floor(name, text);
            Matcher m = SCORE.matcher(text);
            if (m.matches()) score = Digits.whole(m.group(1));
            m = AGO.matcher(text);
            if (!m.matches()) continue;
            long unit = UNITS.get(m.group(2));
            long count = m.group(1).startsWith("a") ? 1 : Digits.whole(m.group(1));
            from = now - (count + 1) * unit - SLACK;
            to = now - count * unit + SLACK;
        }
        return floor == null ? null : new CroesusRun(floor, score, from, to, FloorMoney.unopened(lore));
    }

    private static String floor(String name, String text) {
        Matcher m = FLOOR.matcher(text);
        Integer number = m.find() ? ROMAN.get(m.group(1)) : null;
        if (number != null) return (name.contains("Master") ? "M" : "F") + number;
        m = TIER.matcher(text);
        return m.find() && name.contains("Kuudra") ? "K" + (TIERS.indexOf(m.group(1)) + 1) : null;
    }

    /** Quando ela deve ter acabado. */
    public long when(long now) { return to == 0 ? now : Math.min(now, (from + to) / 2); }

    /**
     * A mesma corrida no histórico, ou nulo. Quando mais de uma serve, vale a mais nova que ainda não tem baú:
     * elas são do mesmo andar e da mesma hora, então o lucro do dia e do andar continua certo.
     */
    public RunLog.Run find(List<RunLog.Run> runs) {
        if (to == 0) return null;
        RunLog.Run found = null;
        for (RunLog.Run r : runs.reversed()) {
            if (r.when < from) break;
            if (r.when > to || !r.floor.equals(floor) || score > 0 && r.score > 0 && r.score != score) continue;
            if (r.chests.isEmpty() == unopened) return r;
            if (found == null) found = r;
        }
        return found;
    }
}
