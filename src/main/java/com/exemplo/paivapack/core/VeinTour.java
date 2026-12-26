package com.exemplo.paivapack.core;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Qual veio minerar agora: o mais perto que ainda não foi minerado há pouco. A ideia é a do Tunnels Maps do SkyHanni (LGPL-2.1). */
public final class VeinTour {
    /** O tempo para um veio voltar a encher. */
    public static final long REST = 60_000;
    private static final double HERE = 6;
    /** Saindo daqui, o jogador terminou este veio. */
    private static final double AWAY = 14;

    private final Map<Integer, Long> rest = new HashMap<>();
    private String ore = "";
    private int goal = -1;
    private boolean there;

    /** Uma vez por conta. @return o veio para onde ir, ou onde o jogador está minerando; -1 se este minério não tem nenhum */
    public int plan(MineMap map, String wanted, double x, double y, double z, long now) {
        List<Integer> veins = map.veins(wanted);
        if (!wanted.equals(ore)) {
            ore = wanted;
            goal = -1;
        }
        // Passar por outro no caminho também conta
        for (int v : veins) if (map.straight(List.of(v), x, y, z) < HERE) rest.put(v, now + REST);
        if (goal >= 0) {
            double far = map.straight(List.of(goal), x, y, z);
            if (far < HERE) there = true;
            if (there && far <= AWAY) {
                rest.put(goal, now + REST);
                return goal;
            }
            if (!there) return goal;
        }
        there = false;
        MineMap.Reach reach = map.from(x, y, z);
        goal = -1;
        for (int v : veins) if (left(v, now) == 0 && (goal < 0 || reach.far(v) < reach.far(goal))) goal = v;
        if (goal < 0) for (int v : veins) if (goal < 0 || left(v, now) < left(goal, now)) goal = v;
        return goal;
    }

    /** O jogador está neste veio agora. */
    public boolean mining() { return goal >= 0 && there; }

    /** Quanto falta para o veio encher, em milissegundos. */
    public long left(int vein, long now) { return Math.max(0, rest.getOrDefault(vein, 0L) - now); }

    public void forget() {
        rest.clear();
        ore = "";
        goal = -1;
        there = false;
    }
}
