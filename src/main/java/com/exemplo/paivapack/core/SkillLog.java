package com.exemplo.paivapack.core;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O XP de cada skill: nível, ritmo e quanto falta. Sai da barra de ação; o Tab completa quando ela só mostra a porcentagem. */
public final class SkillLog {
    /**
     * @param level -1 se ainda não se sabe
     * @param now quanto já há neste nível, e need quanto ele pede; zero se não se sabe
     * @param part de 0 a 1, ou -1
     * @param each quanto vem por vez, em média
     * @param next milésimos até o próximo nível, ou -1; goalIn até a meta
     * @param missing XP até a meta, ou -1
     */
    public record Pace(String skill, int level, double now, double need, double part, double hour, double gained, int gains, double each, long time, long next,
            int goal, double missing, long goalIn, boolean idle) { }

    private static final class Track {
        final Rate rate = new Rate(IDLE);
        int gains;
        int level = -1;
        double now;
        double need;
        double part = -1;
        /** Todo o XP da skill na última leitura, ou -1. */
        double total = -1;
        long last;
    }

    private static final long IDLE = 120_000;
    private static final Pattern GAIN = Pattern.compile("\\+([\\d,.]+) ([A-Z][a-z]+) \\((?:([\\d,.]+)/([\\d,.]+[kMB]?)|([\\d,.]+)%)\\)");
    private static final Pattern TAB = Pattern.compile("([A-Z][a-z]+) (\\d+): (?:([\\d.]+)%|MAX)");

    private final Map<String, Track> tracks = new HashMap<>();
    private String skill;
    private String shown;

    /** @return quanto a barra diz que entrou agora, ou zero se ela é a mesma */
    public double bar(String text, long now) {
        Matcher m = GAIN.matcher(text);
        if (!m.find()) {
            shown = null;
            return 0;
        }
        if (m.group().equals(shown)) return 0;
        shown = m.group();
        skill = m.group(2);
        Track t = tracks.computeIfAbsent(skill, k -> new Track());
        double said = number(m.group(1));
        double gained = said;
        double before = t.total;
        t.total = -1;
        if (m.group(3) != null) {
            double have = number(m.group(3)), cost = number(m.group(4));
            int cap = SkillOver.cap(skill);
            if (cost > 0) {
                t.level = SkillOver.asks(cost);
                t.now = have;
                t.need = cost;
                if (t.level >= 0) t.total = SkillOver.xpAt(t.level) + have;
            } else if (cap > 0) { // no último nível o jogo mostra zero, e o que passou dele
                t.total = SkillOver.xpAt(cap) + have;
                SkillOver.Level over = SkillOver.of(Math.round(t.total), cap);
                t.level = over.level();
                t.now = over.now();
                t.need = over.need();
            }
            t.part = t.need > 0 ? Math.clamp(t.now / t.need, 0, 1) : -1;
        } else {
            t.part = number(m.group(5)) / 100;
            t.now = t.part * t.need;
        }
        // A barra pula ganhos seguidos, mas o total dela não
        if (before >= 0 && t.total > before && now - t.last < IDLE) gained = t.total - before;
        t.last = now;
        t.gains++;
        t.rate.add(gained, now);
        return said;
    }

    /** As linhas da seção Skills do Tab: "Fishing 43: 12.3%". Não mexe no que a barra já disse com exatidão. */
    public void tab(List<String> lines) {
        for (String line : lines) {
            Matcher m = TAB.matcher(line.strip());
            if (!m.matches() || SkillOver.cap(m.group(1)) <= 0) continue;
            Track t = tracks.computeIfAbsent(m.group(1), k -> new Track());
            if (t.total >= 0) continue;
            t.level = Digits.whole(m.group(2));
            t.need = SkillOver.xpAt(t.level + 1) - SkillOver.xpAt(t.level);
            t.part = m.group(3) == null ? 0 : number(m.group(3)) / 100;
            t.now = t.part * t.need;
        }
    }

    /** A última que rendeu, ou nulo. */
    public String skill() { return skill; }

    /** @param wanted o nível que o jogador quer; zero, ou um que já passou, vira o último do jogo. @return nulo se nada se sabe da skill */
    public Pace pace(String name, int wanted, long now) {
        Track t = tracks.get(name);
        if (t == null) return null;
        double hour = t.rate.perHour(now), steady = t.rate.steady(now);
        int cap = SkillOver.cap(name);
        int goal = wanted > t.level ? wanted : t.level < cap ? cap : t.level + 1;
        boolean known = t.level >= 0 && t.need > 0;
        double missing = known ? Math.max(0, SkillOver.xpAt(goal) - SkillOver.xpAt(t.level) - t.now) : -1;
        long next = t.need > 0 ? time(t.need - t.now, steady) : -1;
        return new Pace(name, t.level, t.now, t.need, t.part, hour, t.rate.total(), t.gains, t.gains == 0 ? 0 : t.rate.total() / t.gains, t.rate.time(now), next,
                goal, missing, known ? time(missing, steady) : -1, t.rate.idle(now));
    }

    /** Outro perfil, ou o jogador quer começar de novo. */
    public void clear() {
        tracks.clear();
        skill = shown = null;
    }

    private static long time(double xp, double hour) { return hour <= 0 ? -1 : (long) (Math.max(0, xp) / hour * 3_600_000); }

    private static double number(String text) {
        try {
            return Double.isNaN(FishingText.number(text)) ? 0 : FishingText.number(text);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
