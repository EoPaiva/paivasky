package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/** O caminho a pé entre dois pontos, pelos blocos que existem de verdade. */
public final class Walk {
    /** Verdadeiro se o bloco segura ou barra o jogador. */
    @FunctionalInterface
    public interface Blocks { boolean solid(int x, int y, int z); }

    /** Um lugar que serve de chegada. @param rest o que ainda falta andar depois dele */
    public record Goal(int x, int y, int z, double rest) { }

    private record Node(long key, double cost, double guess) { }

    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
    private static final int DROP = 12;
    private static final double SLANT = Math.sqrt(2);
    /** A linha fica um pouco acima do chão. */
    private static final double LIFT = 0.15;
    private static final double CUT = 0.45;

    private Walk() { }

    /**
     * @param limit quantos lugares olhar antes de desistir
     * @return do começo à chegada, ou nulo se não dá para ir a pé
     */
    public static List<int[]> to(Blocks blocks, int[] from, List<Goal> goals, int limit) {
        Map<Long, Double> best = new HashMap<>();
        Map<Long, Long> before = new HashMap<>();
        Map<Long, Double> ends = new HashMap<>();
        for (Goal g : goals) ends.merge(key(g.x, g.y, g.z), g.rest, Math::min);
        PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingDouble(Node::guess));
        long start = key(from[0], from[1], from[2]);
        best.put(start, 0.0);
        open.add(new Node(start, 0, guess(goals, from[0], from[1], from[2])));
        long found = 0;
        double whole = Double.MAX_VALUE;
        for (int seen = 0; !open.isEmpty() && seen < limit; seen++) {
            Node n = open.poll();
            if (n.guess >= whole) break;
            if (n.cost > best.get(n.key)) continue;
            int x = x(n.key);
            int y = y(n.key);
            int z = z(n.key);
            Double rest = ends.get(n.key);
            if (rest != null && n.cost + rest < whole) {
                whole = n.cost + rest;
                found = n.key;
            }
            for (int[] s : SIDES) {
                int nx = x + s[0];
                int nz = z + s[1];
                boolean slant = s[0] != 0 && s[1] != 0;
                if (slant && (!free(blocks, nx, y, z) || !free(blocks, x, y, nz))) continue; // não corta a quina de uma parede
                int ny = y;
                double cost = slant ? SLANT : 1;
                if (free(blocks, nx, y, nz)) {
                    while (ny > y - DROP && !blocks.solid(nx, ny - 1, nz)) ny--;
                    if (!blocks.solid(nx, ny - 1, nz)) continue;
                    cost += (y - ny) * 0.3;
                } else if (!slant && !blocks.solid(x, y + 2, z) && free(blocks, nx, y + 1, nz)) {
                    ny = y + 1;
                    cost += 0.6;
                } else continue;
                long key = key(nx, ny, nz);
                double so = n.cost + cost;
                if (so >= best.getOrDefault(key, Double.MAX_VALUE)) continue;
                best.put(key, so);
                before.put(key, n.key);
                open.add(new Node(key, so, so + guess(goals, nx, ny, nz)));
            }
        }
        if (whole == Double.MAX_VALUE) return null;
        List<int[]> path = new ArrayList<>();
        for (Long k = found; k != null; k = k == start ? null : before.get(k)) path.add(new int[] {x(k), y(k), z(k)});
        Collections.reverse(path);
        return path;
    }

    private static boolean free(Blocks b, int x, int y, int z) { return !b.solid(x, y, z) && !b.solid(x, y + 1, z); }

    private static double guess(List<Goal> goals, int x, int y, int z) {
        double least = Double.MAX_VALUE;
        for (Goal g : goals) least = Math.min(least, Math.sqrt((double) (g.x - x) * (g.x - x) + (double) (g.z - z) * (g.z - z)) + g.rest);
        return least;
    }

    private static long key(int x, int y, int z) { return (long) (x + 2048) << 24 | (long) (z + 2048) << 12 | y + 1024; }

    private static int x(long key) { return (int) (key >> 24) - 2048; }

    private static int z(long key) { return (int) (key >> 12 & 4095) - 2048; }

    private static int y(long key) { return (int) (key & 4095) - 1024; }

    /** Só os pontos em que a direção muda. */
    public static List<int[]> corners(List<int[]> path) {
        List<int[]> out = new ArrayList<>();
        for (int i = 0; i < path.size(); i++) {
            if (i == 0 || i == path.size() - 1 || !straight(path.get(i - 1), path.get(i), path.get(i + 1))) out.add(path.get(i));
        }
        return out;
    }

    /** Até onde olhar por uma reta mais comprida. */
    private static final int AHEAD = 48;
    /** Meia largura do jogador, com uma folga. */
    private static final double SIDE = 0.35;

    /** O caminho em retas compridas: de um bloco a outro há muitos jeitos igualmente curtos, e o que a busca escolhe costuma ir em zigue-zague. */
    public static List<int[]> corners(Blocks blocks, List<int[]> path) {
        List<int[]> out = new ArrayList<>();
        for (int i = 0; i < path.size(); ) {
            int[] from = path.get(i);
            out.add(from);
            int next = i + 1;
            for (int j = i + 1; j < path.size() && j <= i + AHEAD && path.get(j)[1] == from[1]; j++) if (j == i + 1 || clear(blocks, from, path.get(j))) next = j;
            i = next;
        }
        return out;
    }

    /** Se dá para andar reto de um ao outro, com chão em todo lugar e sem raspar em nada. */
    private static boolean clear(Blocks b, int[] from, int[] to) {
        double dx = to[0] - from[0];
        double dz = to[2] - from[2];
        int y = from[1];
        int count = (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dz)) * 5);
        for (int k = 0; k <= count; k++) {
            double x = from[0] + 0.5 + dx * k / count;
            double z = from[2] + 0.5 + dz * k / count;
            for (int bx = (int) Math.floor(x - SIDE); bx <= (int) Math.floor(x + SIDE); bx++) {
                for (int bz = (int) Math.floor(z - SIDE); bz <= (int) Math.floor(z + SIDE); bz++) if (!free(b, bx, y, bz) || !b.solid(bx, y - 1, bz)) return false;
            }
        }
        return true;
    }

    private static boolean straight(int[] a, int[] b, int[] c) { return b[0] - a[0] == c[0] - b[0] && b[1] - a[1] == c[1] - b[1] && b[2] - a[2] == c[2] - b[2]; }

    /** Os cantos do caminho no mundo, um pouco acima do chão. Em um degrau, sobe antes de entrar nele e desce depois de sair. */
    public static List<double[]> line(List<int[]> path) {
        List<double[]> out = new ArrayList<>();
        for (int i = 0; i < path.size(); i++) {
            int[] p = path.get(i);
            int[] q = i == 0 ? p : path.get(i - 1);
            if (p[1] != q[1] && (p[0] != q[0] || p[2] != q[2])) {
                // A beira do bloco mais alto
                boolean up = p[1] > q[1];
                double dx = Math.signum(p[0] - q[0]) * 0.5;
                double dz = Math.signum(p[2] - q[2]) * 0.5;
                out.add(up ? new double[] {p[0] + 0.5 - dx, p[1] + LIFT, p[2] + 0.5 - dz} : new double[] {q[0] + 0.5 + dx, q[1] + LIFT, q[2] + 0.5 + dz});
            }
            out.add(new double[] {p[0] + 0.5, p[1] + LIFT, p[2] + 0.5});
        }
        return out;
    }

    /** Arredonda os cantos, sem sair do bloco em que eles estão: mais que isso cortaria a quina da parede. */
    public static List<double[]> soften(List<double[]> points) {
        List<double[]> now = points;
        for (int pass = 0; pass < 2 && now.size() > 2; pass++) {
            List<double[]> next = new ArrayList<>(now.size() * 2);
            next.add(now.getFirst());
            for (int i = 0; i < now.size() - 1; i++) {
                double[] a = now.get(i);
                double[] b = now.get(i + 1);
                if (step(a, b)) { // na beira de um degrau, a curva entraria nele
                    if (i > 0) next.add(a);
                    if (i < now.size() - 2) next.add(b);
                    continue;
                }
                double part = Math.min(0.25, CUT / Math.max(1e-6, far(a, b)));
                if (i > 0) next.add(step(now.get(i - 1), a) ? a : between(a, b, part));
                if (i < now.size() - 2) next.add(step(b, now.get(i + 2)) ? b : between(a, b, 1 - part));
            }
            next.add(now.getLast());
            now = next;
        }
        return now;
    }

    private static boolean step(double[] a, double[] b) { return Math.abs(a[1] - b[1]) > 0.9 && Math.hypot(a[0] - b[0], a[2] - b[2]) < 0.8; }

    /** Em que pedaço da linha está o ponto mais perto deste lugar, e a que distância: {pedaço, x, y, z, distância}. */
    public static double[] closest(List<double[]> line, double x, double y, double z) {
        double[] best = {0, x, y, z, Double.MAX_VALUE};
        for (int i = 0; i < line.size(); i++) {
            double[] a = line.get(i);
            double[] b = line.get(Math.min(i + 1, line.size() - 1));
            double dx = b[0] - a[0];
            double dy = b[1] - a[1];
            double dz = b[2] - a[2];
            double all = dx * dx + dy * dy + dz * dz;
            double t = all == 0 ? 0 : Math.clamp(((x - a[0]) * dx + (y - a[1]) * dy + (z - a[2]) * dz) / all, 0, 1);
            double[] p = between(a, b, t);
            double far = far(p, new double[] {x, y, z});
            if (far < best[4]) best = new double[] {i, p[0], p[1], p[2], far};
        }
        return best;
    }

    private static double far(double[] a, double[] b) { return Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2])); }

    private static double[] between(double[] a, double[] b, double t) {
        return new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t};
    }
}
