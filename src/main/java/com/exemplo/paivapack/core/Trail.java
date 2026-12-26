package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.DungeonGrid.Cell;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * O caminho que dá para fazer de verdade pelas salas da dungeon: a pé, pulando, por escadas e, onde não há outro jeito, com Etherwarp.
 * Nunca passa por um bloco. O que não foi lido conta como parede.
 */
public final class Trail {
    /** O lado de um quadrado da dungeon, com a parede que o separa do seguinte. */
    public static final int SIDE = 32;
    public static final int LOW = 30;
    public static final int TALL = 128;
    public static final int WORLD = -200;
    private static final int COUNT = 6;
    private static final int BITS = SIDE * SIDE * TALL;
    private static final int WORDS = BITS / 64;

    /** Os blocos de um quadrado, um bit para cada. Depois de pronto, não muda. */
    public static final class Square {
        private final long[] solid = new long[WORDS];
        private final long[] bad = new long[WORDS];
        private final long[] climb = new long[WORDS];

        /** x e z de 0 a 31, y do mundo. */
        public void solid(int x, int y, int z) { set(solid, x, y, z); }

        /** Ninguém deve pôr o pé ali, como na lava. */
        public void bad(int x, int y, int z) { set(bad, x, y, z); }

        public void climb(int x, int y, int z) { set(climb, x, y, z); }

        private static void set(long[] all, int x, int y, int z) {
            if (y < LOW || y >= LOW + TALL) return;
            int bit = bit(x, y, z);
            all[bit >> 6] |= 1L << (bit & 63);
        }

        public boolean same(Square o) { return o != null && Arrays.equals(solid, o.solid) && Arrays.equals(bad, o.bad) && Arrays.equals(climb, o.climb); }
    }

    /** Aonde chegar. @param reach a que distância já é chegar */
    public record Stop(int x, int y, int z, int reach) { }

    /**
     * Um pedaço do caminho.
     *
     * @param warp   um Etherwarp: o primeiro ponto é o olho de quem está agachado, o segundo é o bloco em que mirar
     * @param hop    teleportes em linha reta: cada ponto depois do primeiro é onde um deles deixa o jogador
     * @param points por onde passar, no mundo
     */
    public record Leg(boolean warp, boolean hop, List<double[]> points) {
        public Leg(boolean warp, List<double[]> points) { this(warp, false, points); }
    }

    /**
     * O que o jogador tem para ir mais rápido.
     *
     * @param warp  até onde vai o Etherwarp; zero se ele não tem, e aí só aparece onde a pé não dá
     * @param hop   quantos blocos anda um teleporte; zero se ele não tem
     * @param quick usar os dois sempre que poupam tempo, não só em voltas longas
     */
    public record Gear(int warp, int hop, boolean quick) { }

    /** O chão alcançado a partir de um lugar. */
    private static final class Flood {
        final double[] cost;
        final int[] from;
        /** De onde veio o Etherwarp que chegou aqui, ou -1. */
        final int[] jumped;
        /** O que havia antes do Etherwarp. */
        Flood before;

        Flood(int n) {
            cost = new double[n];
            from = new int[n];
            jumped = new int[n];
            Arrays.fill(cost, NEVER);
            Arrays.fill(from, -1);
            Arrays.fill(jumped, -1);
        }
    }

    private record Node(int id, double cost) { }

    private record Warp(int from, int to, double cost) { }

    private static final double NEVER = Double.MAX_VALUE;
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
    private static final double SLANT = Math.sqrt(2);
    private static final int DROP = 24;
    /** Quantos blocos um pulo atravessa. */
    private static final int LEAP = 3;
    /** A altura do olho de quem está agachado, na versão nova e na antiga: o bloco tem que aparecer das duas. */
    private static final double[] EYES = {1.27, 1.54};
    /** Um Etherwarp tem que poupar esta distância para valer mais que ir a pé. */
    private static final double WARP = 40;
    /** Com pressa: agachar, mirar e clicar demora o mesmo que andar isto, ou isto se dá para teleportar pelo caminho. */
    private static final double QUICK = 14;
    private static final double QUICK_HOPS = 24;
    /** Com pressa, até quantos seguidos. */
    private static final int WARPS = 4;
    /** Um teleporte só vale se ainda sobra algo para andar depois. */
    private static final int REST = 1;
    private static final double NEAREST = 4;
    /** Quantos lugares olhar de cada lado: primeiro poucos, e muitos só se com poucos não deu. */
    private static final int FEW = 600;
    private static final int SOME = 250;
    private static final int MANY = 6000;
    private static final int LIFTS = 2;

    private double warpCost = WARP;
    private int hop;

    private final Square[] squares = new Square[COUNT * COUNT];
    /** Onde cada quadrado começa em {@link #stand}, em bits; -1 se não faz parte. */
    private final int[] starts = new int[COUNT * COUNT];
    private final int[] order;
    private final long[] stand;
    /** Quantos lugares há antes de cada palavra de {@link #stand}. */
    private final int[] rank;
    private final int[] places;
    private int[] heads;
    private int[] ends;
    private float[] costs;
    private int[] backHeads;
    private int[] backEnds;
    private float[] backCosts;

    /** @param cells  os quadrados por onde se pode passar; os outros são parede */
    public Trail(List<Cell> cells, List<Square> read) {
        Arrays.fill(starts, -1);
        order = new int[cells.size()];
        for (int i = 0; i < cells.size(); i++) {
            Cell c = cells.get(i);
            int at = c.row() * COUNT + c.col();
            squares[at] = read.get(i);
            starts[at] = i * BITS;
            order[i] = at;
        }
        stand = new long[WORDS * cells.size()];
        rank = new int[stand.length + 1];
        for (int i = 0; i < order.length; i++) {
            int x0 = WORLD + order[i] % COUNT * SIDE;
            int z0 = WORLD + order[i] / COUNT * SIDE;
            for (int y = LOW + 1; y < LOW + TALL - 2; y++) for (int z = 0; z < SIDE; z++) for (int x = 0; x < SIDE; x++) {
                if (!free(x0 + x, y, z0 + z) || !free(x0 + x, y + 1, z0 + z) || !solid(x0 + x, y - 1, z0 + z) && !climb(x0 + x, y, z0 + z)) continue;
                int bit = i * BITS + bit(x, y, z);
                stand[bit >> 6] |= 1L << (bit & 63);
            }
        }
        for (int i = 0; i < stand.length; i++) rank[i + 1] = rank[i] + Long.bitCount(stand[i]);
        places = new int[rank[stand.length]];
        for (int i = 0, n = 0; i < stand.length; i++) for (long w = stand[i]; w != 0; w &= w - 1) places[n++] = i << 6 | Long.numberOfTrailingZeros(w);
        link();
    }

    private static int bit(int x, int y, int z) { return ((y - LOW) * SIDE + z) * SIDE + x; }

    private static int square(int x, int z) {
        int col = x - WORLD >> 5;
        int row = z - WORLD >> 5;
        return col < 0 || row < 0 || col >= COUNT || row >= COUNT ? -1 : row * COUNT + col;
    }

    private static boolean has(long[] all, int x, int y, int z) {
        int bit = bit(x - WORLD & 31, y, z - WORLD & 31);
        return (all[bit >> 6] >>> (bit & 63) & 1) != 0;
    }

    private Square at(int x, int y, int z) {
        int at = square(x, z);
        return at < 0 || y < LOW || y >= LOW + TALL ? null : squares[at];
    }

    boolean solid(int x, int y, int z) {
        Square s = at(x, y, z);
        return s == null || has(s.solid, x, y, z);
    }

    private boolean free(int x, int y, int z) {
        Square s = at(x, y, z);
        return s != null && !has(s.solid, x, y, z) && !has(s.bad, x, y, z);
    }

    private boolean climb(int x, int y, int z) {
        Square s = at(x, y, z);
        return s != null && has(s.climb, x, y, z);
    }

    private boolean tall(int x, int y, int z) { return free(x, y, z) && free(x, y + 1, z); }

    /** O número do lugar em que se pode ficar de pé, ou -1. */
    private int id(int x, int y, int z) {
        int at = square(x, z);
        if (at < 0 || starts[at] < 0 || y < LOW || y >= LOW + TALL) return -1;
        int bit = starts[at] + bit(x - WORLD & 31, y, z - WORLD & 31);
        long word = stand[bit >> 6];
        return (word >>> (bit & 63) & 1) == 0 ? -1 : rank[bit >> 6] + Long.bitCount(word & (1L << (bit & 63)) - 1);
    }

    private int x(int id) { return WORLD + order[places[id] / BITS] % COUNT * SIDE + (places[id] & 31); }

    private int y(int id) { return LOW + places[id] % BITS / (SIDE * SIDE); }

    private int z(int id) { return WORLD + order[places[id] / BITS] / COUNT * SIDE + (places[id] >> 5 & 31); }

    // ---- de cada lugar para onde se vai em um passo

    private void link() {
        int n = places.length;
        heads = new int[n + 1];
        ends = new int[n * 8 + 16];
        costs = new float[n * 8 + 16];
        for (int i = 0; i < n; i++) {
            heads[i + 1] = heads[i];
            steps(i, x(i), y(i), z(i));
        }
        backHeads = new int[n + 1];
        int all = heads[n];
        for (int e = 0; e < all; e++) backHeads[ends[e] + 1]++;
        for (int i = 0; i < n; i++) backHeads[i + 1] += backHeads[i];
        int[] next = backHeads.clone();
        backEnds = new int[all];
        backCosts = new float[all];
        for (int i = 0; i < n; i++) for (int e = heads[i]; e < heads[i + 1]; e++) {
            int at = next[ends[e]]++;
            backEnds[at] = i;
            backCosts[at] = costs[e];
        }
    }

    private void add(int from, int to, double cost) {
        if (to < 0) return;
        int at = heads[from + 1]++;
        if (at == ends.length) {
            ends = Arrays.copyOf(ends, at * 2);
            costs = Arrays.copyOf(costs, at * 2);
        }
        ends[at] = to;
        costs[at] = (float) cost;
    }

    private void steps(int i, int x, int y, int z) {
        boolean head = free(x, y + 2, z);
        for (int[] s : SIDES) {
            int nx = x + s[0];
            int nz = z + s[1];
            boolean slant = s[0] != 0 && s[1] != 0;
            if (slant && (!tall(nx, y, z) || !tall(x, y, nz))) continue; // não corta a quina de uma parede
            if (!tall(nx, y, nz)) {
                if (!slant && head && solid(nx, y, nz)) add(i, id(nx, y + 1, nz), 1.6);
                continue;
            }
            int ny = y;
            while (ny > y - DROP && free(nx, ny, nz) && id(nx, ny, nz) < 0) ny--;
            add(i, id(nx, ny, nz), (slant ? SLANT : 1) + (y - ny) * 0.3);
            if (slant || ny == y || !head) continue;
            // Um vão no chão: pula por cima
            for (int far = 1; far <= LEAP; far++) {
                int fx = x + s[0] * far;
                int fz = z + s[1] * far;
                if (!tall(fx, y, fz) || !free(fx, y + 2, fz)) break;
                int to = id(fx, y, fz);
                if (to < 0) continue;
                add(i, to, far + 1);
                break;
            }
        }
        if (climb(x, y, z)) add(i, id(x, y + 1, z), 1.5);
        if (climb(x, y - 1, z)) add(i, id(x, y - 1, z), 1);
    }

    // ---- a conta

    private void spread(Flood f, List<Node> seeds, boolean back) {
        int[] h = back ? backHeads : heads;
        int[] e = back ? backEnds : ends;
        float[] c = back ? backCosts : costs;
        PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingDouble(Node::cost));
        for (Node s : seeds) if (s.cost < f.cost[s.id]) {
            f.cost[s.id] = s.cost;
            open.add(s);
        }
        while (!open.isEmpty()) {
            Node n = open.poll();
            if (n.cost > f.cost[n.id]) continue;
            for (int i = h[n.id]; i < h[n.id + 1]; i++) {
                double so = n.cost + c[i];
                if (so >= f.cost[e[i]]) continue;
                f.cost[e[i]] = so;
                f.from[e[i]] = n.id;
                f.jumped[e[i]] = -1;
                open.add(new Node(e[i], so));
            }
        }
    }

    /**
     * Do jogador por cada parada, na ordem. Uma parada a que não se chega fica de fora.
     *
     * @return os pedaços até cada parada; vazio na que não tem como
     */
    public List<List<Leg>> through(double px, double py, double pz, List<Stop> stops, Gear gear) {
        warpCost = !gear.quick ? WARP : gear.hop > 0 ? QUICK_HOPS : QUICK;
        hop = gear.quick ? gear.hop : 0;
        int range = gear.warp;
        List<List<Leg>> all = new ArrayList<>();
        int at = near(px, py, pz);
        for (Stop stop : stops) {
            List<Leg> legs = new ArrayList<>();
            all.add(legs);
            if (at < 0) continue;
            int end = to(at, stop, range, legs);
            if (end >= 0) at = end;
        }
        return all;
    }

    public List<List<Leg>> through(double px, double py, double pz, List<Stop> stops, int range) { return through(px, py, pz, stops, new Gear(range, 0, false)); }

    /** @return onde parou, ou -1 */
    private int to(int start, Stop stop, int range, List<Leg> legs) {
        Flood goal = new Flood(places.length);
        List<Node> seeds = new ArrayList<>();
        int r = stop.reach;
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) for (int dy = -3; dy <= 3; dy++) {
            int id = id(stop.x + dx, stop.y + dy, stop.z + dz);
            if (id >= 0) seeds.add(new Node(id, Math.abs(dx) + Math.abs(dy) + Math.abs(dz)));
        }
        if (seeds.isEmpty()) return -1;
        spread(goal, seeds, true);
        Flood here = new Flood(places.length);
        spread(here, List.of(new Node(start, 0)), false);
        double walk = goal.cost[start];
        int reach = range > 0 ? range : 57;
        Warp warp = range > 0 || walk == NEVER ? warp(here, goal, reach, walk, FEW, FEW) : null;
        if (warp == null && walk == NEVER) warp = warp(here, goal, reach, walk, SOME, MANY);
        if (warp == null && walk == NEVER) {
            // Um só não basta: um lugar no meio, que se vê daqui
            for (int lift = 1; lift < LIFTS && warp == null; lift++) {
                here = lift(here, reach);
                if (here == null) return -1;
                warp = warp(here, goal, reach, NEVER, FEW, FEW);
                if (warp == null) warp = warp(here, goal, reach, NEVER, SOME, MANY);
            }
            if (warp == null) return -1;
        }
        List<Integer> path = new ArrayList<>();
        if (warp != null) {
            before(here, warp.from, legs);
            legs.add(shot(warp.from, warp.to));
        }
        int now = warp == null ? start : warp.to;
        for (int i = 1; warp != null && warpCost != WARP && range > 0 && i < WARPS; i++) {
            Flood from = new Flood(places.length);
            spread(from, List.of(new Node(now, 0)), false);
            Warp more = warp(from, goal, reach, goal.cost[now], FEW, FEW);
            if (more == null) break;
            before(from, more.from, legs);
            legs.add(shot(more.from, more.to));
            now = more.to;
        }
        path.add(now);
        while (goal.from[now] >= 0) path.add(now = goal.from[now]);
        walk(path, legs);
        return now;
    }

    /** Do começo até este lugar, com os Etherwarps que já houve. */
    private void before(Flood f, int end, List<Leg> legs) {
        List<Integer> path = new ArrayList<>(List.of(end));
        int now = end;
        while (f.from[now] >= 0) path.addFirst(now = f.from[now]);
        if (f.before != null) {
            before(f.before, f.jumped[now], legs);
            legs.add(shot(f.jumped[now], now));
        }
        walk(path, legs);
    }

    /** O par que faz o caminho mais curto: um lugar daqui que vê um lugar de onde se chega ao fim. */
    private Warp warp(Flood here, Flood goal, int range, double walk, int near, int far) {
        int[] a = pick(here.cost, null, near);
        int[] b = pick(goal.cost, walk == NEVER ? here.cost : null, far);
        double best = walk;
        Warp found = null;
        for (int from : a) {
            double so = here.cost[from] + warpCost;
            if (so >= best) break;
            for (int to : b) {
                if (so + goal.cost[to] >= best) break;
                if (!sees(from, to, range)) continue;
                best = so + goal.cost[to];
                found = new Warp(from, to, best);
                break;
            }
        }
        return found;
    }

    private Flood lift(Flood here, int range) {
        int[] a = pick(here.cost, null, SOME);
        double[] rest = new double[places.length];
        Arrays.fill(rest, 0);
        int[] b = pick(rest, here.cost, MANY);
        Flood next = new Flood(places.length);
        next.before = here;
        List<Node> seeds = new ArrayList<>();
        int[] jumped = new int[places.length];
        for (int to : b) for (int from : a) {
            if (!sees(from, to, range)) continue;
            seeds.add(new Node(to, here.cost[from] + warpCost));
            jumped[to] = from;
            break;
        }
        if (seeds.isEmpty()) return null;
        for (Node s : seeds) next.jumped[s.id] = jumped[s.id];
        spread(next, seeds, false);
        return next;
    }

    /** Um lugar de cada canto, do mais perto ao mais longe: olhar todos demoraria. @param not os que já se alcança ficam de fora */
    private int[] pick(double[] cost, double[] not, int most) {
        int[] all = new int[places.length];
        int n = 0;
        for (int i = 0; i < cost.length; i++) if (cost[i] != NEVER && (not == null || not[i] == NEVER)) all[n++] = i;
        int[] sorted = Arrays.stream(all, 0, n).boxed().sorted(Comparator.comparingDouble(i -> cost[i])).mapToInt(i -> i).toArray();
        for (int cube = 1; ; cube++) {
            int[] out = new int[most];
            int kept = 0;
            Set<Long> used = new HashSet<>();
            for (int i : sorted) {
                if (!used.add((long) Math.floorDiv(x(i), cube) << 40 ^ (long) (Math.floorDiv(z(i), cube) & 0xFFFFF) << 16 ^ y(i))) continue;
                if (kept == most) {
                    kept = -1;
                    break;
                }
                out[kept++] = i;
            }
            if (kept >= 0 || cube == 12) return Arrays.copyOf(out, kept < 0 ? most : kept);
        }
    }

    // ---- a mira

    /** Se quem se agacha em um lugar vê o bloco embaixo do outro, sem nada no meio. */
    private boolean sees(int from, int to, int range) {
        int bx = x(to);
        int by = y(to) - 1;
        int bz = z(to);
        if (!solid(bx, by, bz)) return false; // em uma escada não há onde parar
        return aim(x(from), y(from), z(from), bx, by, bz, range) != null;
    }

    private double[] aim(int x, int y, int z, int bx, int by, int bz, int range) {
        for (double high : new double[] {0.95, 0.5}) {
            double[] to = {bx + 0.5, by + high, bz + 0.5};
            boolean clear = true;
            for (double eye : EYES) {
                double dx = to[0] - x - 0.5;
                double dy = to[1] - y - eye;
                double dz = to[2] - z - 0.5;
                double far = Math.sqrt(dx * dx + dy * dy + dz * dz);
                clear &= far > NEAREST && far < range - 0.5 && hits(x + 0.5, y + eye, z + 0.5, dx, dy, dz, bx, by, bz);
                if (!clear) break;
            }
            if (clear) return to;
        }
        return null;
    }

    /** Se o primeiro bloco nesta direção é aquele. */
    private boolean hits(double ox, double oy, double oz, double dx, double dy, double dz, int bx, int by, int bz) {
        int x = (int) Math.floor(ox);
        int y = (int) Math.floor(oy);
        int z = (int) Math.floor(oz);
        int sx = dx > 0 ? 1 : -1;
        int sy = dy > 0 ? 1 : -1;
        int sz = dz > 0 ? 1 : -1;
        double tx = dx == 0 ? NEVER : ((dx > 0 ? x + 1 : x) - ox) / dx;
        double ty = dy == 0 ? NEVER : ((dy > 0 ? y + 1 : y) - oy) / dy;
        double tz = dz == 0 ? NEVER : ((dz > 0 ? z + 1 : z) - oz) / dz;
        double stepX = dx == 0 ? 0 : sx / dx;
        double stepY = dy == 0 ? 0 : sy / dy;
        double stepZ = dz == 0 ? 0 : sz / dz;
        while (Math.min(tx, Math.min(ty, tz)) <= 1) {
            if (tx <= ty && tx <= tz) {
                x += sx;
                tx += stepX;
            } else if (ty <= tz) {
                y += sy;
                ty += stepY;
            } else {
                z += sz;
                tz += stepZ;
            }
            if (x == bx && y == by && z == bz) return true;
            if (solid(x, y, z)) return false;
        }
        return false;
    }

    private Leg shot(int from, int to) {
        double[] eye = {x(from) + 0.5, y(from) + EYES[1], z(from) + 0.5};
        double[] at = aim(x(from), y(from), z(from), x(to), y(to) - 1, z(to), Integer.MAX_VALUE);
        return new Leg(true, List.of(eye, at));
    }

    // ---- a linha

    /** O chão em que o jogador está, ou o mais perto dele; -1 se não há. */
    private int near(double px, double py, double pz) {
        int x = (int) Math.floor(px);
        int z = (int) Math.floor(pz);
        int top = (int) Math.floor(py + 0.01);
        for (int y = top + 1; y > top - DROP; y--) {
            int id = id(x, y, z);
            if (id >= 0) return id;
            if (y <= top && solid(x, y, z)) break;
        }
        int best = -1;
        double least = NEVER;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int dy = -DROP; dy <= 2; dy++) {
            int id = id(x + dx, top + dy, z + dz);
            double far = dx * dx + dz * dz + dy * dy * 0.25;
            if (id < 0 || far >= least) continue;
            least = far;
            best = id;
        }
        return best;
    }

    /** Junta em retas o que dá, e as compridas viram teleportes para quem tem o item. */
    private void walk(List<Integer> path, List<Leg> legs) {
        List<int[]> straight = new ArrayList<>();
        for (int i = 0; i < path.size(); ) {
            straight.add(new int[] {x(path.get(i)), y(path.get(i)), z(path.get(i))});
            int next = i + 1;
            for (int j = i + 2; j < path.size() && j < i + (hop > 0 ? 128 : 48) && y(path.get(j)) == y(path.get(i)) && y(path.get(j - 1)) == y(path.get(i)); j++) if (clear(path.get(i), path.get(j))) next = j;
            i = next;
        }
        List<double[]> line = Walk.line(straight);
        List<double[]> feet = new ArrayList<>(List.of(line.getFirst()));
        for (int i = 1; i < line.size(); i++) {
            double[] a = line.get(i - 1);
            double[] b = line.get(i);
            double far = Math.hypot(b[0] - a[0], b[2] - a[2]);
            int count = hop == 0 || a[1] != b[1] ? 0 : (int) ((far - REST) / hop);
            if (count > 0) {
                if (feet.size() > 1) legs.add(new Leg(false, Walk.soften(feet)));
                List<double[]> lands = new ArrayList<>(List.of(a));
                for (int k = 1; k <= count; k++) {
                    double part = k * hop / far;
                    lands.add(new double[] {a[0] + (b[0] - a[0]) * part, a[1], a[2] + (b[2] - a[2]) * part});
                }
                legs.add(new Leg(false, true, lands));
                feet = new ArrayList<>(List.of(lands.getLast()));
            }
            feet.add(b);
        }
        legs.add(new Leg(false, Walk.soften(feet)));
    }

    /** Se dá para andar em linha reta de um ao outro, com chão embaixo e sem raspar em nada. */
    private boolean clear(int a, int b) {
        int y = y(a);
        double dx = x(b) - x(a);
        double dz = z(b) - z(a);
        double far = Math.sqrt(dx * dx + dz * dz);
        int parts = (int) Math.ceil(far * 5);
        double wx = -dz / far * 0.35;
        double wz = dx / far * 0.35;
        for (int i = 0; i <= parts; i++) {
            double mx = x(a) + 0.5 + dx * i / parts;
            double mz = z(a) + 0.5 + dz * i / parts;
            for (int side = -1; side <= 1; side++) if (id((int) Math.floor(mx + wx * side), y, (int) Math.floor(mz + wz * side)) < 0) return false;
        }
        return true;
    }
}
