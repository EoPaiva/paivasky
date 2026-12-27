package com.exemplo.paivapack.core;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** XP de skill por hora, tirado da barra de ação. */
public final class SkillLog {
    private static final Pattern GAIN = Pattern.compile("\\+([\\d,.]+) ([A-Z][a-z]+) \\((?:([\\d,.]+)/([\\d,.]+)([kMB]?)|[\\d,.]+%)\\)");

    private Rate rate = new Rate(120_000);
    private String skill;
    private String shown;
    private double needed;

    /** @return quanto XP entrou agora, ou zero se a barra é a mesma */
    public double bar(String text, long now) {
        Matcher m = GAIN.matcher(text);
        if (!m.find()) {
            shown = null;
            return 0;
        }
        if (m.group().equals(shown)) return 0;
        shown = m.group();
        if (!m.group(2).equals(skill)) {
            skill = m.group(2);
            rate = new Rate(120_000);
        }
        double gained = number(m.group(1));
        rate.add(gained, now);
        needed = -1;
        if (m.group(3) != null) {
            double goal = number(m.group(4)) * switch (m.group(5)) {
                case "k" -> 1e3;
                case "M" -> 1e6;
                case "B" -> 1e9;
                default -> 1;
            };
            if (goal > 0) needed = Math.max(0, goal - number(m.group(3))); // no nível máximo o jogo mostra 0
        }
        return gained;
    }

    public String skill() { return skill; }

    public double total() { return rate.total(); }

    public double perHour(long now) { return rate.perHour(now); }

    public boolean idle(long now) { return rate.idle(now); }

    /** Tempo até o próximo nível, ou -1 se não dá para saber. */
    public long left(long now) {
        double speed = perHour(now);
        return needed < 0 || speed <= 0 ? -1 : (long) (needed / speed * 3_600_000);
    }

    private static double number(String text) {
        try {
            return Double.parseDouble(text.replace(",", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
