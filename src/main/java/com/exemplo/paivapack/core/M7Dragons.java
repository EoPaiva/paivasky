package com.exemplo.paivapack.core;

import java.util.EnumMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Os cinco dragões do andar 7 no Master Mode: quem nasce, para qual ir e como foi cada um. Números do NoammAddons (GPL-3.0). */
public final class M7Dragons {
    public enum Dragon {
        POWER("Power", 27, 59, 0xFF8A8A, 50, 14.5, 13, 45.5, 39.5, 28, 70.5), FLAME("Flame", 85, 56, 0xFFC08A, 62, 72, 8, 47, 102, 28, 77),
        APEX("Apex", 27, 94, 0x9BE8BF, 52, 7, 8, 80, 37, 28, 110), ICE("Ice", 84, 94, 0xA6D8FF, 47, 71.5, 16, 82.5, 96.5, 26, 107.5),
        SOUL("Soul", 56, 125, 0xC9B8FF, 38, 45.5, 13, 113.5, 68.5, 23, 136.5);

        private final String label;
        public final int x;
        public final int z;
        public final int color;
        /** Até quantos ticks depois de nascer ele ainda está parado. */
        private final int still;
        /** Onde ele precisa morrer: x, y e z do menor canto e do maior. */
        public final double[] box;

        Dragon(String label, int x, int z, int color, int still, double... box) {
            this.label = label;
            this.x = x;
            this.z = z;
            this.color = color;
            this.still = still;
            this.box = box;
        }

        public String label() { return label; }
    }

    /** @param part da vida, de 0 a 1 */
    public record Alive(int id, long since, float part, float health, int arrows, int spray) { }

    /** @param ticks quanto ele durou @param spray em que tick levou o Ice Spray, ou -1 */
    public record Report(Dragon dragon, int ticks, int arrows, int spray) { }

    private static final int COUNT = 100;
    /** Nunca nasceu: o que se viu não era ele. */
    private static final int LOST = 20;
    private static final double NEAR = 3;
    private static final double SPRAY = 10;

    private static final Pattern LISTED = Pattern.compile("(\\w+)(?: Dragon)?:? ([\\d.,]+)[kMBT]?❤?", Pattern.CASE_INSENSITIVE);

    private final Map<Dragon, Long> coming = new EnumMap<>(Dragon.class);
    private final Map<Dragon, Alive> alive = new EnumMap<>(Dragon.class);

    public Map<Dragon, Alive> alive() { return alive; }

    public static Dragon near(double x, double z) {
        Dragon best = Dragon.POWER;
        for (Dragon d : Dragon.values()) if (Math.hypot(x - d.x, z - d.z) < Math.hypot(x - best.x, z - best.z)) best = d;
        return best;
    }

    /** As chamas em volta de uma estátua. @return o dragão que começou a nascer agora, ou nulo */
    public Dragon flame(double x, double z, long now) {
        Dragon d = near(x, z);
        if (Math.abs(x - d.x) > NEAR || Math.abs(z - d.z) > NEAR || coming.containsKey(d) || alive.containsKey(d)) return null;
        coming.put(d, now + COUNT);
        return d;
    }

    /** Ticks até ele nascer; zero se não está nascendo. */
    public int left(Dragon d, long now) { return coming.containsKey(d) ? (int) Math.max(0, coming.get(d) - now) : 0; }

    /** Para qual ir. Quando nascem dois, Healer e Tank ficam com o segundo. Nulo se nenhum está nascendo. */
    public Dragon target(String role, long now) {
        boolean second = role.equals("Healer") || role.equals("Tank");
        Dragon pick = null;
        for (Dragon d : Dragon.values()) {
            if (left(d, now) == 0) continue;
            if (pick == null || (second ? left(d, now) >= left(pick, now) : left(d, now) < left(pick, now))) pick = d;
        }
        return pick;
    }

    public void spawned(int id, double x, double z, long now) {
        Dragon d = near(x, z);
        coming.remove(d);
        alive.put(d, new Alive(id, now, 1, 0, 0, -1));
    }

    public Dragon of(int id) {
        for (Map.Entry<Dragon, Alive> e : alive.entrySet()) if (e.getValue().id == id) return e.getKey();
        return null;
    }

    public void health(int id, float part, float health) {
        Dragon d = of(id);
        if (d != null) alive.computeIfPresent(d, (k, a) -> new Alive(id, a.since, part, health, a.arrows, a.spray));
    }

    /** Uma flecha minha acertou. Conta no dragão que ainda está parado. */
    public void arrow(String role, long now) {
        boolean second = role.equals("Healer") || role.equals("Tank");
        Dragon hit = null;
        for (Map.Entry<Dragon, Alive> e : alive.entrySet()) if (now - e.getValue().since <= e.getKey().still && (hit == null || second)) hit = e.getKey();
        if (hit != null) alive.computeIfPresent(hit, (d, a) -> new Alive(a.id, a.since, a.part, a.health, a.arrows + 1, a.spray));
    }

    /** O gelo do Ice Spray apareceu aqui. Vale o primeiro. */
    public void sprayed(double x, double z, long now) {
        Dragon at = near(x, z);
        if (Math.hypot(x - at.x, z - at.z) <= SPRAY) alive.computeIfPresent(at, (d, a) -> a.spray >= 0 ? a : new Alive(a.id, a.since, a.part, a.health, a.arrows, (int) (now - a.since)));
    }

    /** Se esta linha do placar da direita diz que ele está vivo. */
    public static boolean listed(String line, Dragon d) {
        Matcher m = LISTED.matcher(line);
        while (m.find()) if (m.group(1).equalsIgnoreCase(d.label)) return !m.group(2).equals("0");
        return false;
    }

    /** @return como foi, uma vez só; nulo se este não estava vivo */
    public Report gone(int id, long now) {
        Dragon d = of(id);
        if (d == null) return null;
        Alive a = alive.remove(d);
        return new Report(d, (int) (now - a.since), a.arrows, a.spray);
    }

    public void clean(long now) { coming.values().removeIf(at -> now - at >= LOST); }

    public void clear() {
        coming.clear();
        alive.clear();
    }
}
