package com.exemplo.paivapack.core;

import java.util.Arrays;

/** Em que ordem pegar os secrets que faltam, a partir de onde o jogador está, para andar o mínimo no total. */
public final class RoutePlan {
    /** Até aqui a conta é exata; acima, cresce demais, e uma ordem quase perfeita basta. */
    private static final int EXACT = 11;
    /** Um secret tão perto do que uma alavanca ou um superboom abriu deve estar atrás dele. */
    private static final double BEHIND = 8;
    /** Subir e descer demora mais do que andar. */
    private static final double UP = 1.6;

    private RoutePlan() { }

    /** @param left os índices que faltam, em ordem crescente */
    public static int[] order(java.util.List<DungeonData.Step> steps, int[] left, double x, double y, double z) { return order(steps, null, left, x, y, z); }

    /** @param groups que alavanca abre qual secret, de {@link Switches}; ou nulo */
    static int[] order(java.util.List<DungeonData.Step> steps, int[] groups, int[] left, double x, double y, double z) {
        int n = left.length;
        if (n < 2) return left.clone();
        double[][] far = new double[n + 1][n]; // a última linha é o jogador
        int[] needs = new int[n]; // quais têm que vir antes
        for (int i = 0; i < n; i++) {
            DungeonData.Step to = steps.get(left[i]);
            far[n][i] = far(x, y, z, to);
            int previous = left[i] - 1;
            while (previous >= 0 && Switches.is(steps.get(previous).type())) previous--;
            for (int j = 0; j < n; j++) {
                DungeonData.Step from = steps.get(left[j]);
                far[j][i] = far(from.at()[0], from.at()[1], from.at()[2], to);
                if (i == j) continue;
                boolean exit = to.type().equals("exit") && !from.type().equals("exit");
                boolean behind = left[j] == previous && opens(from) && !opens(to) && far[j][i] <= BEHIND;
                if (exit || behind || groups != null && Switches.before(groups[left[j]], groups[left[i]])) needs[i] |= 1 << j;
            }
        }
        int[] best = n <= EXACT ? exact(far, needs, n) : near(far, needs, n);
        int[] out = new int[n];
        for (int i = 0; i < n; i++) out[i] = left[best[i]];
        return out;
    }

    private static boolean opens(DungeonData.Step s) { return s.use() != null || s.tnt() != null || s.mine() != null; }

    static double far(double x, double y, double z, DungeonData.Step s) {
        double dx = s.at()[0] - x;
        double dy = (s.at()[1] - y) * UP;
        double dz = s.at()[2] - z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /** Para cada grupo já pego e cada último, o menor caminho até ali. */
    private static int[] exact(double[][] far, int[] needs, int n) {
        int all = 1 << n;
        double[][] cost = new double[all][n];
        byte[][] from = new byte[all][n];
        for (double[] row : cost) Arrays.fill(row, Double.MAX_VALUE);
        for (int i = 0; i < n; i++) if (needs[i] == 0) cost[1 << i][i] = far[n][i];
        for (int set = 1; set < all; set++) for (int last = 0; last < n; last++) {
            double so = cost[set][last];
            if (so == Double.MAX_VALUE) continue;
            for (int next = 0; next < n; next++) {
                if ((set >> next & 1) != 0 || (needs[next] & ~set) != 0) continue;
                int more = set | 1 << next;
                if (so + far[last][next] < cost[more][next]) {
                    cost[more][next] = so + far[last][next];
                    from[more][next] = (byte) last;
                }
            }
        }
        int last = 0;
        for (int i = 1; i < n; i++) if (cost[all - 1][i] < cost[all - 1][last]) last = i;
        int[] out = new int[n];
        for (int set = all - 1, i = n - 1; i >= 0; i--) {
            out[i] = last;
            int before = from[set][last];
            set &= ~(1 << last);
            last = before;
        }
        return out;
    }

    /** O mais perto de cada vez, e depois desfaz os cruzamentos. */
    private static int[] near(double[][] far, int[] needs, int n) {
        int[] out = new int[n];
        int set = 0;
        int at = n;
        for (int i = 0; i < n; i++) {
            int best = -1;
            for (int j = 0; j < n; j++) if ((set >> j & 1) == 0 && (needs[j] & ~set) == 0 && (best < 0 || far[at][j] < far[at][best])) best = j;
            out[i] = best;
            set |= 1 << best;
            at = best;
        }
        for (boolean better = true; better; ) {
            better = false;
            for (int i = 0; i < n - 1; i++) for (int j = i + 1; j < n; j++) {
                int[] other = out.clone();
                for (int a = i, b = j; a < b; a++, b--) {
                    other[a] = out[b];
                    other[b] = out[a];
                }
                if (allowed(other, needs) && length(far, other) < length(far, out) - 1e-6) {
                    out = other;
                    better = true;
                }
            }
        }
        return out;
    }

    private static boolean allowed(int[] order, int[] needs) {
        int set = 0;
        for (int i : order) {
            if ((needs[i] & ~set) != 0) return false;
            set |= 1 << i;
        }
        return true;
    }

    private static double length(double[][] far, int[] order) {
        double sum = far[order.length][order[0]];
        for (int i = 1; i < order.length; i++) sum += far[order[i - 1]][order[i]];
        return sum;
    }
}
