package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * O nível de uma skill depois do último do jogo. Até o 60 vale a tabela do SkyBlock; daí em diante, a conta do SkyHanni (LGPL-2.1), a mesma que
 * o Sparkling Mutuals usa: cada nível pede mais 600 mil, e esse passo dobra de dez em dez.
 */
public final class SkillOver {
    private static final int[] COSTS = {50, 125, 200, 300, 500, 750, 1000, 1500, 2000, 3500, 5000, 7500, 10_000, 15_000, 20_000, 30_000, 50_000, 75_000, 100_000, 200_000, 300_000, 400_000, 500_000, 600_000, 700_000,
            800_000, 900_000, 1_000_000, 1_100_000, 1_200_000, 1_300_000, 1_400_000, 1_500_000, 1_600_000, 1_700_000, 1_800_000, 1_900_000, 2_000_000, 2_100_000, 2_200_000, 2_300_000, 2_400_000, 2_500_000,
            2_600_000, 2_750_000, 2_900_000, 3_100_000, 3_400_000, 3_700_000, 4_000_000, 4_300_000, 4_600_000, 4_900_000, 5_200_000, 5_500_000, 5_800_000, 6_100_000, 6_400_000, 6_700_000, 7_000_000};
    private static final Map<String, Integer> CAPS = Map.of("Farming", 60, "Mining", 60, "Combat", 60, "Foraging", 57, "Fishing", 50, "Enchanting", 60, "Alchemy", 50, "Carpentry", 50, "Taming", 60, "Hunting", 50);
    private static final Pattern NAME = Pattern.compile("([A-Za-z]+) ([IVXLCDM]+|\\d+)");
    private static final Pattern TOTAL = Pattern.compile("(?:Total XP: )?([\\d,.]+[kMB]?)(?: XP)?");
    private static final Pattern GAIN = Pattern.compile("\\+[\\d.,]+ ([A-Za-z]+) \\(([\\d.,]+)/([\\d.,]+[kMB]?)\\)");
    private static final int FIRST = 7_600_000;
    private static final int STEP = 600_000;
    /** Muito acima do que alguém alcança: um texto estragado não pode prender a conta. */
    private static final int MOST = 1000;

    /** @param now quanto já tem dentro deste nível @param need quanto ele pede @param over tudo o que passou do último nível do jogo */
    public record Level(int level, long now, long need, long over) { }

    /** @param at a linha que diz que acabou @param xp a do XP @param roman se o menu escreve em romanos */
    public record Sheet(String skill, int at, int xp, Level level, boolean roman) {
        public String write(int n) { return roman ? Roman.write(n) : "" + n; }
    }

    public record Up(String skill, int from, int to) { }

    private final Map<String, Integer> known = new HashMap<>();

    private static long total(int level) {
        long sum = 0;
        for (int i = 0; i < Math.min(level, COSTS.length); i++) sum += COSTS[i];
        return sum;
    }

    /** O último nível do jogo, ou zero se não é uma skill com tabela. */
    static int cap(String skill) { return CAPS.getOrDefault(skill, 0); }

    /** O nível em que o próximo custa isto, ou -1. */
    static int asks(double cost) {
        for (int i = 0; i < COSTS.length; i++) if (COSTS[i] == Math.round(cost)) return i;
        return -1;
    }

    /** Todo o XP que um nível pede desde o começo, também depois do último do jogo. */
    static double xpAt(int level) {
        double sum = total(level), need = FIRST, step = STEP;
        for (int i = COSTS.length; i < Math.min(level, MOST); i++) {
            sum += need;
            need += step;
            if ((i + 1) % 10 == 0) step *= 2;
        }
        return sum;
    }

    public static Level of(long xp, int cap) {
        long left = Math.max(0, xp);
        int level = 0;
        while (level < COSTS.length && left >= COSTS[level]) left -= COSTS[level++];
        long need = level < COSTS.length ? COSTS[level] : FIRST, step = STEP;
        while (level >= COSTS.length && left >= need && level < MOST) {
            left -= need;
            level++;
            need += step;
            if (level % 10 == 0) step = Math.min(step * 2, Long.MAX_VALUE / 4);
            if (need < 0 || need > Long.MAX_VALUE / 4) need = Long.MAX_VALUE / 4;
        }
        return new Level(level, left, need, Math.max(0, xp - total(cap)));
    }

    /** O item de uma skill no máximo. @return nulo se não é, ou se outro mod já escreveu os níveis extras */
    public static Sheet read(String name, List<String> lines) {
        Matcher m = NAME.matcher(name.strip());
        if (!m.matches() || !CAPS.containsKey(m.group(1)) || lines.stream().anyMatch(l -> l.toUpperCase(Locale.ROOT).contains("OVERFLOW"))) return null;
        boolean roman = !Character.isDigit(m.group(2).charAt(0));
        int cap = Roman.of(m.group(2));
        if (cap < 1 || cap > COSTS.length) return null;
        int at = -1;
        for (int i = 0; i < lines.size() && at < 0; i++) if (lines.get(i).strip().equalsIgnoreCase("Max Skill level reached!")) at = i;
        if (at < 0) return null;
        for (int i = at + 1; i < Math.min(lines.size(), at + 5); i++) {
            Matcher t = TOTAL.matcher(lines.get(i).strip());
            if (!t.matches()) continue;
            long xp = xp(t.group(1));
            return xp < total(cap) ? null : new Sheet(m.group(1), at, i, of(xp, cap), roman);
        }
        return null;
    }

    /** A barra de ação, onde uma skill no máximo mostra o que passou dela. A primeira leitura só guarda. */
    public List<Up> bar(String text) {
        List<Up> all = new ArrayList<>();
        Matcher m = GAIN.matcher(text);
        while (m.find()) {
            Integer cap = CAPS.get(m.group(1));
            if (cap == null) continue;
            if (xp(m.group(3)) != 0) {
                known.remove(m.group(1));
                continue;
            }
            int level = of(total(cap) + xp(m.group(2)), cap).level;
            Integer old = known.put(m.group(1), level);
            if (old != null && level > old && level > cap) all.add(new Up(m.group(1), old, level));
        }
        return all;
    }

    /** Outro perfil tem outros níveis. */
    public void clear() { known.clear(); }

    private static long xp(String text) {
        String s = text.replace(",", "");
        double times = switch (s.charAt(s.length() - 1)) { case 'k' -> 1e3; case 'M' -> 1e6; case 'B' -> 1e9; default -> 1; };
        try {
            return Math.round(Double.parseDouble(times == 1 ? s : s.substring(0, s.length() - 1)) * times);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
