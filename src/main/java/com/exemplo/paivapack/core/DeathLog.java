package com.exemplo.paivapack.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A vida do jogador nos últimos segundos, e o que ela conta quando ele morre. */
public final class DeathLog {
    /** Quanto tempo antes da morte fica guardado. */
    public static final long WINDOW = 10_000;
    private static final int KEPT = 20;
    private static final Pattern MINE = Pattern.compile("\\s*☠ You ((?:were|was|fell|died|burn|drown|suffocat|got|starv).*?)(?: and became a ghost)?[.!]?");
    private static final Pattern KILLER = Pattern.compile(".* by (.+)");

    /** @param at em milissegundos antes da morte; zero é a morte */
    public record Point(long at, long health) { }

    /** @param at em milissegundos antes da morte */
    public record Hit(long at, long damage) { }

    /**
     * @param by    quem matou, ou "" se não foi um mob
     * @param how   o que o jogo disse, em inglês: "fell into the void"
     * @param place onde foi, ou ""
     * @param saves o que salvaria da morte e estava em recarga
     */
    public record Death(long when, String by, String how, String place, long most, List<Point> points, List<String> saves) {
        public Death {
            points = List.copyOf(points);
            saves = List.copyOf(saves);
        }

        /** Cada vez que a vida caiu, da mais antiga para a mais nova. */
        public List<Hit> hits() {
            List<Hit> hits = new ArrayList<>();
            for (int i = 1; i < points.size(); i++) {
                long lost = points.get(i - 1).health - points.get(i).health;
                if (lost > 0) hits.add(new Hit(points.get(i).at, lost));
            }
            return hits;
        }

        public Hit biggest() {
            Hit most = null;
            for (Hit h : hits()) if (most == null || h.damage > most.damage) most = h;
            return most;
        }

        /** Quanto durou a queda: do golpe que tirou o jogador da vida cheia até a morte. -1 se não havia vida cheia nos dados. */
        public long took() {
            if (most <= 0) return -1;
            for (int i = points.size() - 2; i >= 0; i--) if (points.get(i).health >= most * 0.9) return points.get(i + 1).at;
            return -1;
        }
    }

    private record Sample(long when, long health, long most) { }

    private final Deque<Sample> samples = new ArrayDeque<>();
    private final Deque<Death> deaths = new ArrayDeque<>();

    /** A vida que a barra mostrou agora. */
    public void see(long now, long health, long most) {
        while (!samples.isEmpty() && now - samples.getFirst().when > WINDOW) samples.removeFirst();
        Sample last = samples.peekLast();
        if (last != null && last.health == health && samples.size() > 1) {
            // Vida parada guarda só o começo e o fim do trecho
            Sample before = samples.stream().skip(samples.size() - 2L).findFirst().orElseThrow();
            if (before.health == health) samples.removeLast();
        }
        samples.addLast(new Sample(now, health, most));
    }

    /** Outro mundo: o que veio antes não conta. */
    public void forget() { samples.clear(); }

    /** Como foi a morte do próprio jogador, ou nulo se a mensagem não é disso. */
    public static String how(String message) {
        Matcher m = MINE.matcher(message);
        return m.matches() ? m.group(1) : null;
    }

    public Death die(long now, String how, String place, List<String> saves) {
        List<Point> points = new ArrayList<>();
        long most = 0;
        for (Sample s : samples) {
            if (now - s.when > WINDOW || s.health <= 0) continue;
            points.add(new Point(now - s.when, s.health));
            most = Math.max(most, s.most);
        }
        points.add(new Point(0, 0));
        Death death = new Death(now, killer(how), how, place, most, points, saves);
        samples.clear();
        deaths.addFirst(death);
        if (deaths.size() > KEPT) deaths.removeLast();
        return death;
    }

    /** Da mais nova para a mais antiga. */
    public List<Death> deaths() { return List.copyOf(deaths); }

    /** O mob que matou, ou "" se não foi um. */
    public static String killer(String how) {
        Matcher m = KILLER.matcher(how);
        return m.matches() ? m.group(1) : "";
    }
}
