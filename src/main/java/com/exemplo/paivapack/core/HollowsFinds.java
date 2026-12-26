package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Os lugares já achados em um lobby das Crystal Hollows, na ordem em que apareceram. */
public final class HollowsFinds {
    /** O quanto se sabe do lugar: alguém falou, o jogador esteve lá, ou o ponto exato. */
    public enum Sure { TOLD, SEEN, EXACT }

    public enum Crystal { MISSING, HELD, PLACED }

    public record Find(HollowsPlace place, double x, double y, double z, Sure sure) {
        public double far(double px, double py, double pz) { return Math.sqrt((x - px) * (x - px) + (y - py) * (y - py) + (z - pz) * (z - pz)); }
    }

    private static final Pattern LOBBY = Pattern.compile("\\d+/\\d+/\\d+ (m\\w+)");
    private static final double SAME = 60;
    private static final int MOST = 24;

    private final List<Find> all = new ArrayList<>();

    /** @return se o lugar é novo; saber melhor de um já achado só o corrige */
    public boolean add(HollowsPlace place, double x, double y, double z, Sure sure) {
        if (!inside(x, y, z) || nucleus(x, z) || !place.quarter.near(x, y, z)) return false;
        Find next = new Find(place, x, y, z, sure);
        for (int i = 0; i < all.size(); i++) {
            Find old = all.get(i);
            // Pode haver mais de uma Fairy Grotto; dos outros lugares, só um
            if (old.place != place || place == HollowsPlace.GROTTO && old.far(x, y, z) > SAME) continue;
            if (sure.compareTo(old.sure) > 0) all.set(i, next);
            return false;
        }
        if (all.size() >= MOST) return false;
        all.add(next);
        return true;
    }

    /** Os lugares com coordenada em uma fala: "divan 610 90 300, temple 300 80 310". @return os que são novos */
    public List<HollowsPlace> read(String message) {
        List<HollowsPlace> added = new ArrayList<>();
        int from = message.indexOf(": ") + 1;
        List<Coords> found = Coords.find(message);
        for (int i = 0; i < found.size(); i++) {
            Coords c = found.get(i);
            HollowsPlace place = c.start() < from ? null : last(message.substring(from, c.start()));
            // O nome também pode vir depois, quando só há uma
            if (place == null && found.size() == 1) place = HollowsPlace.said(message.substring(c.end()));
            if (place != null && add(place, c.x(), c.y(), c.z(), Sure.TOLD)) added.add(place);
            from = c.end();
        }
        return added;
    }

    private static HollowsPlace last(String text) {
        int cut = Math.max(text.lastIndexOf(','), Math.max(text.lastIndexOf('|'), text.lastIndexOf(';')));
        HollowsPlace near = cut < 0 ? null : HollowsPlace.said(text.substring(cut));
        return near != null ? near : HollowsPlace.said(text);
    }

    public List<Find> all() { return all; }

    /** O achado mais perto deste tipo, ou nulo. */
    public Find of(HollowsPlace place, double x, double y, double z) {
        Find best = null;
        for (Find f : all) if (f.place == place && (best == null || f.far(x, y, z) < best.far(x, y, z))) best = f;
        return best;
    }

    /** Se já se sabe o ponto exato: não é preciso procurar mais. */
    public boolean exact(HollowsPlace place) { return all.stream().anyMatch(f -> f.place == place && f.sure == Sure.EXACT); }

    public static boolean inside(double x, double y, double z) { return x >= 202 && x < 824 && z >= 202 && z < 824 && y >= 0 && y < 190; }

    /** O centro, onde não há nenhum destes lugares. */
    public static boolean nucleus(double x, double z) { return x >= 463 && x < 563 && z >= 463 && z < 563; }

    /** O estado de um cristal na aba dos jogadores; nulo se a aba não mostra os cristais. */
    public static Crystal crystal(List<String> tab, String name) {
        for (String line : tab) {
            String l = line.strip();
            if (!l.startsWith(name + ": ")) continue;
            if (l.endsWith("Not Found")) return Crystal.MISSING;
            if (l.endsWith("Not Placed")) return Crystal.HELD;
            if (l.endsWith("Placed")) return Crystal.PLACED;
        }
        return null;
    }

    /** O nome do servidor no placar ("m77CK"), ou vazio. */
    public static String lobby(List<String> board) {
        for (String line : board) {
            Matcher m = LOBBY.matcher(line);
            if (m.find()) return m.group(1);
        }
        return "";
    }

    /** Os achados em uma linha para a party, que outros mods também entendem. */
    public static String say(List<Find> finds) {
        StringBuilder text = new StringBuilder();
        for (Find f : finds) {
            String one = f.place.title + " " + Coords.format((int) Math.floor(f.x), (int) Math.floor(f.y), (int) Math.floor(f.z));
            if (text.length() + one.length() > 220) break;
            text.append(text.isEmpty() ? "" : " | ").append(one);
        }
        return text.toString();
    }
}
