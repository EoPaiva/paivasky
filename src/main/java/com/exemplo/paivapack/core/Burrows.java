package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Buracos do evento da Diana: os que o jogo já mostra com partículas e onde está o próximo.
 * A conta da curva da pá e a da flecha seguem o SkyHanni (LGPL-2.1).
 */
public final class Burrows {
    public record Spot(int x, int y, int z) { }

    public record Point(double x, double y, double z) {
        double to(Point o) { return Math.sqrt((x - o.x) * (x - o.x) + (y - o.y) * (y - o.y) + (z - o.z) * (z - o.z)); }

        Point minus(Point o) { return new Point(x - o.x, y - o.y, z - o.z); }

        double length() { return Math.sqrt(x * x + y * y + z * z); }

        double[] axes() { return new double[] {x, y, z}; }

        static Point of(double[] a) { return new Point(a[0], a[1], a[2]); }

        Spot block() { return new Spot((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z)); }
    }

    public enum Kind { START, MOB, TREASURE }

    private static final class Found {
        boolean enchant;
        Kind kind;
        long at;
    }

    /** As partículas de um buraco se repetem; sem elas por esse tempo com o jogador perto, ele acabou. */
    private static final long GONE = 1500;
    private static final double STEP = 3;
    private static final int SHAFT = 20;
    /** A partir desta distância já é outro buraco. */
    private static final int CLOSE = 5;
    /** Quantas correntes o servidor deixa abertas. */
    private static final int CHAINS = 7;
    private static final long DOUBT = 4000;
    private static final double SAME = 0.01;
    /** Os limites da ilha, com folga. */
    private static final int[] LOW = {-310, 40, -270};
    private static final int[] HIGH = {220, 150, 240};

    private final Map<Spot, Found> found = new HashMap<>();
    private final List<Point> curve = new ArrayList<>();
    private final List<Point> arrow = new ArrayList<>();
    /** O que as flechas já apontaram: cada buraco cavado aponta para o próximo da corrente dele. */
    private final List<Spot> arrows = new ArrayList<>();
    /** Desde quando o jogador está perto de um palpite sem aparecer buraco nenhum. */
    private final Map<Spot, Long> empty = new HashMap<>();
    /** O palpite da pá. Jogar de novo troca só este. */
    private Spot cast;
    private Spot last;

    // ---- buracos à vista

    /** @param kind nulo para a partícula de encantamento, que todo buraco tem */
    public void trace(Spot at, Kind kind, long now) {
        Found f = found.computeIfAbsent(at, k -> new Found());
        if (kind == null) f.enchant = true;
        else f.kind = kind;
        f.at = now;
    }

    public Map<Spot, Kind> seen() {
        Map<Spot, Kind> all = new HashMap<>();
        found.forEach((spot, f) -> { if (f.enchant && f.kind != null) all.put(spot, f.kind); });
        return all;
    }

    /** @param near diz se o jogador está perto o bastante para receber as partículas daquele ponto */
    public void forget(long now, Predicate<Spot> near) {
        for (Iterator<Map.Entry<Spot, Found>> i = found.entrySet().iterator(); i.hasNext();) {
            var e = i.next();
            if (now - e.getValue().at > GONE && near.test(e.getKey())) i.remove();
        }
    }

    public void dug(Spot at) {
        found.remove(at);
        arrow.clear();
        arrows.removeIf(s -> close(s, at));
        if (cast != null && close(cast, at)) cast = null;
        if (last != null && close(last, at)) last = null;
    }

    /** O palpite mais novo, ou nulo. */
    public Spot guess() { return last; }

    /** Todos os palpites, do mais velho ao mais novo. Onde o buraco de verdade já apareceu, o palpite não conta. */
    public List<Spot> guesses() {
        List<Spot> all = new ArrayList<>(arrows);
        if (cast != null && arrows.stream().noneMatch(s -> close(s, cast))) all.add(cast);
        var seen = seen().keySet();
        all.removeIf(s -> seen.stream().anyMatch(f -> close(s, f)));
        return all;
    }

    private static boolean close(Spot a, Spot b) { return (a.x - b.x) * (a.x - b.x) + (a.z - b.z) * (a.z - b.z) <= CLOSE * CLOSE; }

    /** Tira o palpite que o jogador foi conferir e não tinha nada. @param near se ele está em cima do ponto com a pá na mão */
    public void doubt(long now, Predicate<Spot> near) {
        empty.keySet().removeIf(s -> !near.test(s));
        for (Spot s : guesses()) {
            if (!near.test(s) || now - empty.computeIfAbsent(s, k -> now) < DOUBT) continue;
            arrows.remove(s);
            if (s.equals(cast)) cast = null;
            if (s.equals(last)) last = null;
        }
    }

    public void reset() {
        found.clear();
        curve.clear();
        arrow.clear();
        arrows.clear();
        empty.clear();
        cast = null;
        last = null;
    }

    // ---- a curva que sai da pá

    public void spade() { curve.clear(); }

    public void spark(Point p) {
        if (!curve.isEmpty() && (p.to(curve.getLast()) > STEP || curve.stream().anyMatch(o -> o.to(p) < SAME))) return;
        curve.add(p);
        if (curve.size() < 4) return;
        Point end = end(curve);
        if (end != null) last = cast = new Point(end.x, end.y - 0.5, end.z).block();
    }

    /** As partículas andam em uma curva de Bézier que termina no buraco; os primeiros pontos já dizem onde. */
    static Point end(List<Point> points) {
        double[][] axes = new double[3][];
        for (int a = 0; a < 3; a++) {
            axes[a] = cubic(points, a);
            if (axes[a] == null) return null;
        }
        Point speed = new Point(axes[0][1], axes[1][1], axes[2][1]);
        if (speed.length() < 1e-6) return null;
        double t = 3 * weight(speed) / speed.length();
        double[] at = new double[3];
        for (int a = 0; a < 3; a++) at[a] = axes[a][0] + t * (axes[a][1] + t * (axes[a][2] + t * axes[a][3]));
        return Double.isFinite(at[0] + at[1] + at[2]) ? Point.of(at) : null;
    }

    /** Distância até o primeiro ponto de controle, que depende de para onde o jogador olhava. */
    static double weight(Point speed) {
        double wanted = -Math.atan2(speed.y, Math.hypot(speed.x, speed.z));
        double low = -Math.PI / 2;
        double high = Math.PI / 2;
        for (int i = 0; i < 60; i++) {
            double mid = (low + high) / 2;
            if (Math.atan2(Math.sin(mid) - 0.75, Math.cos(mid)) < wanted) low = mid;
            else high = mid;
        }
        return Math.sqrt(25 - 24 * Math.sin((low + high) / 2));
    }

    /** Mínimos quadrados de grau 3, com a ordem de chegada como tempo. */
    private static double[] cubic(List<Point> points, int axis) {
        double[][] m = new double[4][5];
        for (int i = 0; i < points.size(); i++) {
            double[] powers = {1, i, (double) i * i, (double) i * i * i};
            double value = points.get(i).axes()[axis];
            for (int r = 0; r < 4; r++) {
                for (int c = 0; c < 4; c++) m[r][c] += powers[r] * powers[c];
                m[r][4] += powers[r] * value;
            }
        }
        for (int c = 0; c < 4; c++) {
            int best = c;
            for (int r = c + 1; r < 4; r++) if (Math.abs(m[r][c]) > Math.abs(m[best][c])) best = r;
            double[] swap = m[c];
            m[c] = m[best];
            m[best] = swap;
            if (Math.abs(m[c][c]) < 1e-9) return null;
            for (int r = 0; r < 4; r++) {
                if (r == c) continue;
                double f = m[r][c] / m[c][c];
                for (int k = c; k < 5; k++) m[r][k] -= f * m[c][k];
            }
        }
        return new double[] {m[0][4] / m[0][0], m[1][4] / m[1][1], m[2][4] / m[2][2], m[3][4] / m[3][3]};
    }

    // ---- a flecha que aparece em cima do buraco cavado

    /**
     * @param near distância mínima que a cor da flecha indica
     * @param far distância máxima
     * @param ground diz se um buraco pode ficar naquele bloco
     */
    public void arrow(Point p, int near, int far, Predicate<Spot> ground) {
        if (arrow.stream().anyMatch(o -> o.to(p) < SAME)) return;
        arrow.add(p);
        if (arrow.size() <= SHAFT) return;
        Point[] shaft = shaft(arrow);
        if (shaft == null) return;
        arrow.clear();
        Spot at = along(shaft[0], shaft[1], near, far, ground);
        if (at == null) return;
        arrows.removeIf(s -> close(s, at));
        arrows.add(at);
        if (arrows.size() > CHAINS) arrows.removeFirst();
        last = at;
    }

    /** Base e ponta. A ponta é o lado com mais pontos fora da haste. */
    static Point[] shaft(List<Point> points) {
        for (int i = 0; i < points.size(); i++) {
            for (int j = i + 1; j < points.size(); j++) {
                Point a = points.get(i);
                Point way = points.get(j).minus(a);
                double size = way.length();
                List<Point> on = new ArrayList<>();
                List<Point> off = new ArrayList<>();
                for (Point p : points) (away(p.minus(a), way, size) < 0.005 ? on : off).add(p);
                if (on.size() < SHAFT || off.isEmpty()) continue;
                on.sort(Comparator.comparingDouble(p -> dot(p.minus(a), way)));
                Point first = on.getFirst();
                Point last = on.getLast();
                double toFirst = off.stream().mapToDouble(p -> p.to(first)).sum();
                double toLast = off.stream().mapToDouble(p -> p.to(last)).sum();
                return toLast < toFirst ? new Point[] {first, last} : new Point[] {last, first};
            }
        }
        return null;
    }

    private static double dot(Point a, Point b) { return a.x * b.x + a.y * b.y + a.z * b.z; }

    private static double away(Point p, Point way, double size) {
        double cx = p.y * way.z - p.z * way.y;
        double cy = p.z * way.x - p.x * way.z;
        double cz = p.x * way.y - p.y * way.x;
        return Math.sqrt(cx * cx + cy * cy + cz * cz) / size;
    }

    /** O bloco cujo centro a reta acerta melhor. O erro conta em relação à distância, porque a reta é só tão exata quanto a flecha. */
    static Spot along(Point base, Point tip, int near, int far, Predicate<Spot> ground) {
        Point way = tip.minus(base);
        double size = way.length();
        double[] d = {way.x / size, way.y / size, way.z / size};
        double[] from = {base.x, base.y - 1.5, base.z};
        double reach = far;
        for (int a = 0; a < 3; a++) {
            if (Math.abs(d[a]) > 1e-9) reach = Math.min(reach, Math.max((LOW[a] - from[a]) / d[a], (HIGH[a] - from[a]) / d[a]));
        }
        int axis = -1;
        for (int a = 0; a < 3; a++) {
            if (Math.abs(d[a]) * reach > 0.9 && (axis < 0 || Math.abs(d[a]) < Math.abs(d[axis]))) axis = a;
        }
        if (axis < 0) return null;
        Spot best = null;
        double error = Double.MAX_VALUE;
        for (int i = 1; i <= Math.abs(d[axis]) * reach; i++) {
            double t = i / Math.abs(d[axis]);
            if (t < near - 1 || t > far + 1) continue;
            Point at = new Point(from[0] + d[0] * t, from[1] + d[1] * t, from[2] + d[2] * t);
            Spot block = at.block();
            if (!ground.test(block)) continue;
            Point center = new Point(block.x + 0.5, block.y + 0.5, block.z + 0.5);
            double off = away(center.minus(Point.of(from)), new Point(d[0], d[1], d[2]), 1) / t;
            if (off < error - 1e-9) {
                error = off;
                best = block;
            }
        }
        return best;
    }
}
