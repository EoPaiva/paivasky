package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Quais minibosses de slayer são do jogador. A placa deles não diz o dono: vale o que apareceu perto junto com a mensagem do servidor, ou o
 * que o jogador acertou.
 */
public final class SlayerKills {
    /** Vai na mensagem do grupo: a mesma palavra para os dois idiomas. */
    public static final String BOSS = "Slayer boss";

    private record Seen(String name, double distance, long at) { }

    private static final Pattern SPAWNED = Pattern.compile("SLAYER MINI-BOSS (.+) has spawned!|MINIBOSS! An? (.+) spawned!");
    private static final long TOGETHER = 3000;
    private static final double NEAR = 24;

    private final Map<Integer, Seen> seen = new HashMap<>();
    private final Map<String, Long> announced = new HashMap<>();
    private final Set<Integer> mine = new HashSet<>();
    private final Set<Integer> fallen = new HashSet<>();
    private final Set<Integer> born = new HashSet<>();

    /** O miniboss que nasceu para o jogador, ou nulo. */
    public static String spawned(String chat) {
        Matcher m = SPAWNED.matcher(chat.strip());
        return !m.matches() ? null : m.group(1) != null ? m.group(1) : m.group(2);
    }

    public void announced(String name, long now) {
        announced.put(name, now);
        seen.forEach((id, s) -> claim(id, s));
    }

    /** Só a primeira vez que cada um aparece conta. */
    public void seen(int id, String name, double distance, long now) {
        if (seen.containsKey(id)) return;
        Seen s = new Seen(name, distance, now);
        seen.put(id, s);
        claim(id, s);
    }

    private void claim(int id, Seen s) {
        Long at = announced.get(s.name);
        if (at != null && Math.abs(at - s.at) <= TOGETHER && s.distance <= NEAR && mine.add(id)) born.add(id);
    }

    public void hit(int id) { if (seen.containsKey(id)) mine.add(id); }

    public boolean mine(int id) { return mine.contains(id); }

    /** Verdadeiro uma vez só, quando nasce um para o jogador. O que ele só ajudou a matar não conta. */
    public boolean born(int id) { return born.remove(id); }

    /** Verdadeiro uma vez só, na morte de um que era do jogador. */
    public boolean fell(int id) { return fallen.add(id) && mine.contains(id); }

    public void reset() {
        fallen.clear();
        born.clear();
        seen.clear();
        announced.clear();
        mine.clear();
    }

    /** O que vai no grupo quando um morre. Quem usa o mod vê a marca no lugar. */
    public static String message(String name, int x, int y, int z) { return spot(fallen(name), x, y, z); }

    public static String fallen(String name) { return name + t(" morto", " dead"); }

    /** O que vai no grupo quando um nasce. */
    public static String spot(String name, int x, int y, int z) { return Coords.format(x, y, z) + " | " + name; }

    /** A marca é de um boss ou miniboss que já morreu, em qualquer dos dois idiomas. */
    public static boolean dead(String mark) { return mark.endsWith(" morto") || mark.endsWith(" dead"); }

    /** Se a marca nova, "Ana: Sven Alpha morto", toma o lugar desta outra: a última morte da mesma pessoa, ou o mesmo mob quando nasceu. */
    public static boolean replaces(String mark, String old) {
        int at = mark.indexOf(": ");
        if (!dead(mark) || at < 0 || !old.startsWith(mark.substring(0, at + 2))) return false;
        return dead(old) || old.equals(mark.substring(0, mark.lastIndexOf(' '))) || old.endsWith(BOSS) && CombatText.miniboss(mark) == null;
    }
}
