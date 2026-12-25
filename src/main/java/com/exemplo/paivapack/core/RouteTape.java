package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.DungeonData.Step;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** A gravação de uma rota: por onde o jogador andou e o que fez, até cada secret. As posições são as de dentro da sala. */
public final class RouteTape {
    /** Um desvio menor do que isto não muda o caminho. */
    private static final double STRAIGHT = 0.9;
    public static final int MOST = 60;
    private final List<Step> steps = new ArrayList<>();
    private final List<int[]> path = new ArrayList<>();
    /** Onde o caminho não pode ser simplificado: a chegada de um Etherwarp e o ponto de onde ele saiu. */
    private final List<int[]> fixed = new ArrayList<>();
    private final List<int[]> ether = new ArrayList<>();
    private final List<int[]> mine = new ArrayList<>();
    private final List<int[]> use = new ArrayList<>();
    private final List<int[]> tnt = new ArrayList<>();

    public void walk(int x, int y, int z) {
        int[] p = {x, y, z};
        if (path.isEmpty() || !Arrays.equals(path.getLast(), p)) path.add(p);
    }

    /** @param at o bloco em que ele parou em cima */
    public void ether(int x, int y, int z) {
        if (!path.isEmpty()) fixed.add(path.getLast());
        ether.add(new int[] {x, y, z});
        walk(x, y + 1, z);
        fixed.add(path.getLast());
    }

    public void mine(int x, int y, int z) { once(mine, x, y, z); }

    public void use(int x, int y, int z) { once(use, x, y, z); }

    public void tnt(int x, int y, int z) { once(tnt, x, y, z); }

    private static void once(List<int[]> all, int x, int y, int z) {
        int[] p = {x, y, z};
        if (all.stream().noneMatch(o -> Arrays.equals(o, p))) all.add(p);
    }

    /** Um secret foi pego aqui: o passo acaba. Falso se é o mesmo de antes, ou se a rota ficou longa demais. */
    public boolean secret(String type, int x, int y, int z) {
        int[] at = {x, y, z};
        if (steps.size() >= MOST || steps.stream().anyMatch(s -> Arrays.equals(s.at(), at))) return false;
        steps.add(new Step(array(straight(path, fixed)), array(ether), array(mine), array(use), array(tnt), null, type, at));
        int[] last = path.isEmpty() ? null : path.getLast();
        clear();
        if (last != null) path.add(last);
        return true;
    }

    /** Joga fora o que foi gravado desde o último secret e, se não há nada disso, o último secret. */
    public void undo() {
        if (path.size() < 2 && ether.isEmpty() && mine.isEmpty() && use.isEmpty() && tnt.isEmpty() && !steps.isEmpty()) steps.removeLast();
        clear();
    }

    private void clear() {
        for (List<int[]> all : List.of(path, fixed, ether, mine, use, tnt)) all.clear();
    }

    public int size() { return steps.size(); }

    /** O que já foi gravado e, se o jogador ainda andou depois do último secret, a saída. */
    public List<Step> finish() {
        List<Step> all = new ArrayList<>(steps);
        if (!all.isEmpty() && path.size() > 3) all.add(new Step(array(straight(path, fixed)), array(ether), array(mine), array(use), array(tnt), null, "exit", path.getLast()));
        return all;
    }

    /** O caminho ainda sem secret, para mostrar enquanto grava. */
    public List<int[]> open() { return path; }

    public List<Step> steps() { return steps; }

    private static int[][] array(List<int[]> all) { return all.isEmpty() ? null : all.toArray(int[][]::new); }

    /** Só as curvas do caminho: tira os pontos que estão quase na reta entre dois outros. */
    static List<int[]> straight(List<int[]> path, List<int[]> fixed) {
        if (path.size() < 3) return path;
        boolean[] keep = new boolean[path.size()];
        int from = 0;
        for (int i = 1; i < path.size(); i++) {
            int[] p = path.get(i);
            if (i < path.size() - 1 && fixed.stream().noneMatch(f -> f == p)) continue;
            curves(path, from, i, keep);
            from = i;
        }
        List<int[]> out = new ArrayList<>();
        for (int i = 0; i < keep.length; i++) if (keep[i]) out.add(path.get(i));
        return out;
    }

    private static void curves(List<int[]> path, int from, int to, boolean[] keep) {
        keep[from] = keep[to] = true;
        int far = -1;
        double most = STRAIGHT;
        for (int i = from + 1; i < to; i++) {
            double d = off(path.get(i), path.get(from), path.get(to));
            if (d > most) {
                most = d;
                far = i;
            }
        }
        if (far < 0) return;
        curves(path, from, far, keep);
        curves(path, far, to, keep);
    }

    /** A distância de um ponto até o trecho entre dois outros. */
    private static double off(int[] p, int[] a, int[] b) {
        double dx = b[0] - a[0];
        double dy = b[1] - a[1];
        double dz = b[2] - a[2];
        double length = dx * dx + dy * dy + dz * dz;
        double f = length == 0 ? 0 : Math.clamp(((p[0] - a[0]) * dx + (p[1] - a[1]) * dy + (p[2] - a[2]) * dz) / length, 0, 1);
        return Math.sqrt(Math.pow(p[0] - a[0] - f * dx, 2) + Math.pow(p[1] - a[1] - f * dy, 2) + Math.pow(p[2] - a[2] - f * dz, 2));
    }
}
