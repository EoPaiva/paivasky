package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.List;

/** O esconde-esconde do Hideyho: os vinte lugares, a planta da mansão e quando dizer onde ele está. Conferido no Sparkling Mutuals (LGPL-2.1) e no Shiny Hunter (MIT). */
public final class Hideyho {
    public record Spot(int x, int y, int z, String pt, String en) {
        /** Dentro da mansão ou fora dela. */
        public boolean inside() { return Hideyho.inside(x + 0.5, z + 0.5); }

        public String label() { return (inside() ? t("Dentro", "Inside") : t("Fora", "Outside")) + (pt.isEmpty() ? "" : ", " + t(pt, en)); }
    }

    /** A que distância de um lugar conhecido ele já está parado ali. */
    static final double NEAR = 3.5;
    /** Depois disto sem aparecer, a procura acabou. */
    static final long WAIT = 90_000;
    public static final List<Spot> SPOTS = List.of(at(13, 71, -88, "atrás", "back"), at(-4, 68, -64, "no meio", "middle"), at(19, 70, -24, "cemitério", "graveyard"), at(-28, 72, -80, "à esquerda", "left"),
            at(-4, 71, -79, "embaixo, atrás", "bottom back"), at(37, 70, -14, "cemitério", "graveyard"), at(-20, 71, -80, "embaixo, à esquerda", "bottom left"), at(-6, 87, -63, "sótão", "attic"),
            at(13, 79, -50, "em cima, à direita", "top right"), at(27, 71, -53, "à direita", "right"), at(12, 71, -61, "embaixo, à direita", "bottom right"), at(0, 79, -78, "em cima, atrás", "top back"),
            at(-13, 79, -84, "em cima, atrás", "top back"), at(-13, 79, -57, "em cima, à esquerda", "top left"), at(0, 71, -56, "no meio", "middle"), at(-7, 79, -83, "em cima, atrás", "top back"),
            at(-17, 71, -59, "embaixo, à esquerda", "bottom left"), at(18, 79, -63, "em cima, à direita", "top right"), at(-21, 79, -78, "em cima, atrás", "top back"), at(-8, 87, -70, "sótão", "attic"));
    /** Os cantos da mansão, x e z, andando em volta dela. */
    private static final double[][] WALLS = {{-28.5, -46.5}, {-28.5, -75.5}, {-23.5, -75.5}, {-24.5, -85.5}, {10, -87}, {10, -84}, {17, -84}, {17, -76}, {21, -76}, {21, -55}, {17, -55}, {17, -47}};

    private boolean searching;
    private long since;
    private Spot before;
    private Spot told;
    private boolean finished;

    private static Spot at(int x, int y, int z, String pt, String en) { return new Spot(x, y, z, pt, en); }

    public static boolean inside(double x, double z) {
        boolean in = false;
        for (int i = 0, j = WALLS.length - 1; i < WALLS.length; j = i++) {
            double[] a = WALLS[i], b = WALLS[j];
            if (a[1] > z != b[1] > z && x < (b[0] - a[0]) * (z - a[1]) / (b[1] - a[1]) + a[0]) in = !in;
        }
        return in;
    }

    /** O lugar conhecido em que ele está, ou nulo: ele aparece vindo de baixo da terra. */
    public static Spot near(double x, double y, double z) {
        Spot best = null;
        double least = NEAR * NEAR;
        for (Spot s : SPOTS) {
            double dx = s.x - Math.floor(x), dy = s.y - Math.floor(y), dz = s.z - Math.floor(z), d = dx * dx + dy * dy + dz * dz;
            if (d > least || best != null && d == least) continue;
            least = d;
            best = s;
        }
        return best;
    }

    /** Só a fala dele, nunca a de um jogador que a repita. @param at onde ele está agora, ou nulo */
    public void heard(String text, Spot at, long now) {
        if (text.equals("[MOB] Hideyho: Close your eyes and then come find me!") || text.equals("[MOB] Hideyho: No peeking!")) {
            if (searching || finished) return;
            before = at == null ? told : at;
            searching = true;
            since = now;
        } else if (searching && (text.equals("[MOB] Hideyho: Aah! You found me!") || text.equals("[MOB] Hideyho: Hehe, you found me!"))) {
            searching = false;
            finished = true;
        }
    }

    /** @return o lugar que ainda não foi dito, ou nulo */
    public Spot settled(Spot at, long now) {
        if (searching && now - since > WAIT) searching = false;
        if (at == null || (searching ? at.equals(before) : told != null || finished)) return null;
        finished |= searching;
        searching = false;
        return told = at;
    }

    public boolean searching() { return searching; }

    public void clear() {
        searching = finished = false;
        before = told = null;
    }
}
