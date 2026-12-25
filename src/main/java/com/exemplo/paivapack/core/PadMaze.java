package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * O labirinto de teleportes. Ao chegar em uma cela o servidor vira o jogador para o lado da placa certa. Cada teleporte é uma
 * pista, e a chance de cada placa junta todas: uma pista torta não descarta a certa. As placas vêm em grupos de quatro, uma cela
 * por grupo.
 */
public final class PadMaze {
    private static final int CELL = 4;
    /** Quanto a direção costuma passar longe do meio da placa certa: em blocos, e mais um tanto por bloco de distância. */
    private static final double LOOSE = 0.35;
    private static final double SPREAD = 0.03;
    /** Uma pista que não combina nada ainda deixa esta chance. */
    private static final double DOUBT = 1e-3;
    /** O jogador é deixado ao lado da placa, nunca mais longe que isto do meio dela. */
    private static final double NEAR = 2.2;
    /** Menos que isto não vale mostrar. */
    private static final double WORTH = 0.04;
    private static final double SURE = 0.9;

    private final List<double[]> pads;
    private final boolean[] used;
    /** O logaritmo da chance de cada uma, sem somar 1. */
    private final double[] score;
    private final double[] chance;
    private boolean started;
    private int next = -1;

    /** @param pads o meio de cada placa, {x, z} */
    public PadMaze(List<double[]> pads) {
        this.pads = List.copyOf(pads);
        used = new boolean[pads.size()];
        score = new double[pads.size()];
        chance = new double[pads.size()];
    }

    /** O jogador foi levado de um lugar a outro. @param yaw para onde o servidor o virou, em graus */
    public void moved(double fromX, double fromZ, double x, double z, float yaw) {
        int from = nearest(fromX, fromZ);
        int to = nearest(x, z);
        if (from < 0 && to < 0) return; // longe das placas: o servidor só corrigiu o lugar do jogador
        if (from >= 0) used[from] = true;
        if (to >= 0) used[to] = true;
        started = true;
        double wayX = -Math.sin(Math.toRadians(yaw));
        double wayZ = Math.cos(Math.toRadians(yaw));
        for (int i = 0; i < score.length; i++) {
            double dx = pads.get(i)[0] - x;
            double dz = pads.get(i)[1] - z;
            double ahead = dx * wayX + dz * wayZ;
            double side = (dx * wayZ - dz * wayX) / (LOOSE + SPREAD * Math.hypot(dx, dz));
            score[i] += Math.log((ahead > 0 ? Math.exp(-side * side / 2) : 0) + DOUBT);
        }
        weigh();
        next = to < 0 ? -1 : choose(to, x, z, yaw);
    }

    private void weigh() {
        double most = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < score.length; i++) if (!used[i]) most = Math.max(most, score[i]);
        double sum = 0;
        for (int i = 0; i < score.length; i++) sum += chance[i] = used[i] ? 0 : Math.exp(score[i] - most);
        if (sum > 0) for (int i = 0; i < chance.length; i++) chance[i] /= sum;
    }

    private int nearest(double x, double z) {
        int best = -1;
        double least = NEAR * NEAR;
        for (int i = 0; i < pads.size(); i++) {
            double far = square(pads.get(i)[0] - x) + square(pads.get(i)[1] - z);
            if (far <= least) {
                least = far;
                best = i;
            }
        }
        return best;
    }

    private static double square(double v) { return v * v; }

    /** Nesta cela: a que tem mais chance; quase empatadas, a que está mais perto da direção de agora. */
    private int choose(int to, double x, double z, float yaw) {
        int best = -1;
        double most = -Double.MAX_VALUE;
        int first = to / CELL * CELL;
        for (int i = first; i < first + CELL; i++) {
            if (used[i]) continue;
            double angle = Math.toDegrees(Math.atan2(pads.get(i)[1] - z, pads.get(i)[0] - x)) - 90 - yaw;
            double good = chance[i] * 1000 - Math.abs(angle - 360 * Math.rint(angle / 360)) / 180;
            if (good > most) {
                most = good;
                best = i;
            }
        }
        return best;
    }

    public boolean used(int pad) { return used[pad]; }

    /** De 0 a 1. */
    public double chance(int pad) { return chance[pad]; }

    /** As que ainda podem ser a certa, a mais provável primeiro; vazio antes do primeiro teleporte. */
    public List<Integer> maybe() {
        List<Integer> left = new ArrayList<>();
        if (started) for (int i = 0; i < used.length; i++) if (chance[i] >= WORTH) left.add(i);
        left.sort(Comparator.comparingDouble(i -> -chance[i]));
        return left;
    }

    /** A saída, quando já dá para ter certeza; senão -1. */
    public int exit() {
        List<Integer> left = maybe();
        return !left.isEmpty() && chance[left.getFirst()] >= SURE ? left.getFirst() : -1;
    }

    /** A placa a pisar agora, ou -1. */
    public int next() { return next; }
}
