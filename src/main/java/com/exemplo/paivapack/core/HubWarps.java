package com.exemplo.paivapack.core;

import java.util.List;
import java.util.function.Predicate;

/** Qual viagem do Hub deixa mais perto de um lugar. Os pontos de chegada são do SBO (Apache-2.0). Modificado por uPaiva desde 2026-12-23: reescrito em Java e reduzido. */
public final class HubWarps {
    /** @param extra quantos blocos a mais custa sair dali */
    private record Warp(String id, double x, double y, double z, double extra) {
        double to(double tx, double ty, double tz) { return away(x, y, z, tx, ty, tz) + extra; }
    }

    private static final List<Warp> ALL = List.of(new Warp("hub", 0.5, 77, -0.5, 0), new Warp("castle", -250, 130, 45, 0), new Warp("wizard", 44.5, 119, 93.5, 0), new Warp("da", 91.5, 75, 173.5, 0),
            new Warp("stonks", -36.5, 70, -81.5, 0), new Warp("taylor", 29.5, 73, -41.5, 0), new Warp("museum", 29.5, 72, 1.5, 0), new Warp("crypt", -160.5, 62, -106.5, 10));
    private static final double WALK = 60;
    /** A tela de viagem também leva tempo: só vale se poupar isto. */
    private static final double WORTH = 25;

    private HubWarps() { }

    private static double away(double x, double y, double z, double tx, double ty, double tz) { return Math.sqrt((x - tx) * (x - tx) + (y - ty) * (y - ty) + (z - tz) * (z - tz)); }

    /** @param locked se o jogador não tem o pergaminho daquele lugar @return o lugar, ou nulo se é melhor ir andando */
    public static String best(double x, double y, double z, double tx, double ty, double tz, Predicate<String> locked) {
        double walk = away(x, y, z, tx, ty, tz);
        if (walk < WALK) return null;
        Warp best = null;
        for (Warp w : ALL) if (!locked.test(w.id) && (best == null || w.to(tx, ty, tz) < best.to(tx, ty, tz))) best = w;
        return best == null || walk - best.to(tx, ty, tz) < WORTH ? null : best.id;
    }
}
