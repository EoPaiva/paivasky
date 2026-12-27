package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.TreeMap;

/** O jeito mais barato de chegar a um shard: comprar pronto, fundir ou misturar. O mod só mostra os passos; quem funde é o jogador. */
public final class Fusion {
    private static final double NEVER = Double.POSITIVE_INFINITY;
    /** Quantos caminhos abrir antes de ficar com o melhor encontrado. */
    private static final int LIMIT = 700;
    /** E no máximo este tempo, para o PC mais lento também ter uma resposta. */
    private static final long BUDGET = 900_000_000L;
    /** Quantos passos seguintes guardar de cada caminho; os cortados entram na prova. */
    private static final int WIDE = 24;
    private static final double SAME = 1e-6;

    /** @param need quantos uma fusão gasta  @param hunt dá para caçar */
    public record Shard(String id, String name, int need, boolean hunt) { }

    /** @param into para cada shard, as fusões que o produzem: entrada, entrada, quantos saem, repetido */
    public record Table(List<Shard> shards, int[][] into, Map<String, Integer> byId) {
        public static Table parse(String text) {
            List<Shard> shards = new ArrayList<>();
            Map<Integer, List<int[]>> found = new HashMap<>();
            for (String line : text.split("\\R")) {
                if (line.startsWith("S|")) {
                    String[] f = line.split("\\|");
                    shards.add(new Shard(f[1], f[2], Integer.parseInt(f[3]), f[4].equals("1")));
                } else if (line.startsWith("F|")) {
                    String[] f = line.split("\\|");
                    List<int[]> to = found.computeIfAbsent(Integer.parseInt(f[1]), k -> new ArrayList<>());
                    for (String block : f[3].split(";")) {
                        int cut = block.indexOf('>');
                        int[] b = numbers(block.substring(cut + 1));
                        for (int a : numbers(block.substring(0, cut))) for (int c : b) to.add(new int[] {a, c, Integer.parseInt(f[2])});
                    }
                }
            }
            int[][] into = new int[shards.size()][];
            Map<String, Integer> byId = new HashMap<>();
            for (int i = 0; i < into.length; i++) {
                into[i] = found.getOrDefault(i, List.of()).stream().flatMapToInt(Arrays::stream).toArray();
                byId.put(shards.get(i).id, i);
            }
            return new Table(shards, into, byId);
        }

        private static int[] numbers(String ranges) {
            List<Integer> all = new ArrayList<>();
            for (String r : ranges.split(",")) {
                int cut = r.indexOf('-');
                int from = Integer.parseInt(cut < 0 ? r : r.substring(0, cut));
                int to = cut < 0 ? from : Integer.parseInt(r.substring(cut + 1));
                for (int i = from; i <= to; i++) all.add(i);
            }
            return all.stream().mapToInt(Integer::intValue).toArray();
        }

        /** Quantos saem dessa fusão, ou zero se ela não existe. */
        public int yields(int a, int b, int out) {
            int[] r = into[out];
            for (int i = 0; i < r.length; i += 3) if (r[i] == a && r[i + 1] == b || r[i] == b && r[i + 1] == a) return r[i + 2];
            return 0;
        }
    }

    /**
     * @param more  fabricar mais {@code count}, em vez de terminar com {@code count}
     * @param worth contar o que os seus shards valem; senão só o que sai do bolso agora
     */
    public record Goal(int shard, long count, boolean more, boolean worth) { }

    /**
     * @param own  o que o jogador tem
     * @param kept o que ele não quer gastar
     * @param buys se o perfil pode comprar; senão o que falta é caçado
     */
    public record Purse(long[] own, long[] kept, boolean buys, Visits.Rates rates) { }

    /** Uma fusão repetida. @param cost quanto valem as entradas dela */
    public record Step(int a, int b, int out, int yields, long times, double cost) { }

    /**
     * @param steps  na ordem em que dá para fazer
     * @param buy    o que comprar, ou caçar se o perfil não compra
     * @param used   o que sai do estoque
     * @param left   o que sobra das fusões
     * @param paid   moedas que saem do bolso
     * @param worth  quanto os shards usados renderiam vendidos
     * @param proven nenhuma outra combinação da tabela custa menos
     */
    public record Route(List<Step> steps, Map<Integer, Long> buy, Map<Integer, Long> used, Map<Integer, Long> left, double paid, double worth, boolean proven) {
        public long fusions() { return steps.stream().mapToLong(Step::times).sum(); }

        public long hunted() { return buy.values().stream().mapToLong(Long::longValue).sum(); }
    }

    /** @param best a melhor de todas  @param ready só comprar pronto  @param fused sem comprar o shard pronto; nulas quando não dá */
    public record Answer(Route best, Route ready, Route fused, long need) { }

    private final Table table;
    private final Goal goal;
    private final Purse purse;
    private final boolean bought;
    private final int n;
    private final long[] have;
    private final double[] value;
    private final double[] first;
    private final long[] lacks;
    private final long[] tries = new long[6];
    private final int[] needs;
    /** A pior primeiro, para ser trocada quando aparece uma melhor. */
    private final PriorityQueue<Next> wide = new PriorityQueue<>(Comparator.comparingDouble(Next::guess).thenComparingLong(Next::times).reversed());
    private double dropped;
    /** O piso de cada unidade: nenhum caminho a consegue por menos. */
    private double[] floor;
    /** Quanto custa uma unidade começando do zero, para escolher por onde ir. */
    private double[] fresh;
    /** A receita mais barata de cada shard começando do zero; -1 quando comprar ou caçar sai melhor. */
    private final int[] how;
    private final Map<Long, Double> prices = new HashMap<>();

    private Fusion(Table table, Goal goal, Purse purse, boolean bought) {
        this.table = table;
        this.goal = goal;
        this.purse = purse;
        this.bought = bought;
        n = table.shards.size();
        have = new long[n];
        value = new double[n];
        first = new double[n];
        lacks = new long[n];
        how = new int[n];
        needs = table.shards.stream().mapToInt(Shard::need).toArray();
        for (int i = 0; i < n; i++) {
            have[i] = Math.max(0, purse.own[i] - (i == goal.shard ? 0 : purse.kept[i]));
            value[i] = goal.worth && purse.buys && have[i] > 0 && i != goal.shard ? Math.max(0, purse.rates.sell(table.shards.get(i).id, 1)) : 0;
            first[i] = price(i, 1);
        }
        floor = relax(true);
        fresh = relax(false);
    }

    public static Answer solve(Table table, Goal goal, Purse purse) {
        long want = goal.more ? purse.own[goal.shard] + goal.count : Math.max(goal.count, 0);
        long need = Math.max(0, want - purse.own[goal.shard]);
        if (need == 0) return new Answer(new Route(List.of(), Map.of(), Map.of(), Map.of(), 0, 0, true), null, null, 0);
        Fusion all = new Fusion(table, goal, purse, true);
        double whole = all.price(goal.shard, need);
        Route ready = whole == NEVER ? null : new Route(List.of(), Map.of(goal.shard, need), Map.of(), Map.of(), purse.buys ? whole : 0, 0, false);
        Route fused = new Fusion(table, goal, purse, false).search(want);
        Route best = all.search(want);
        if (fused != null && fused.steps.isEmpty()) fused = null;
        return new Answer(best, ready, fused, need);
    }

    // ---- preços

    /** Comprar (ou caçar) essa quantidade. */
    private double price(int i, long count) {
        if (count <= 0) return 0;
        if (!bought && i == goal.shard) return NEVER;
        if (!purse.buys) return table.shards.get(i).hunt ? count : NEVER;
        return prices.computeIfAbsent((long) i << 40 | count, k -> {
            double p = purse.rates.buy(table.shards.get(i).id, count);
            return p > 0 ? p : NEVER;
        });
    }

    /** Cobrir essa falta com o que há no estoque e o resto comprado. */
    private double cover(int i, long count) {
        if (count <= 0) return 0;
        long mine = Math.min(count, have[i]);
        return mine * value[i] + price(i, count - mine);
    }

    private static double times(double count, double each) { return count <= 0 ? 0 : count * each; }

    private double[] relax(boolean stock) {
        double[] m = new double[n];
        Arrays.fill(how, -1);
        for (int i = 0; i < n; i++) m[i] = stock && have[i] > 0 ? Math.min(value[i], first[i]) : first[i];
        for (boolean moved = true; moved; ) {
            moved = false;
            for (int i = 0; i < n; i++) {
                int[] r = table.into[i];
                for (int k = 0; k < r.length; k += 3) {
                    double c = (m[r[k]] * needs[r[k]] + m[r[k + 1]] * needs[r[k + 1]]) / r[k + 2];
                    if (c < m[i] - 1e-9 * Math.max(1, c)) {
                        m[i] = c;
                        how[i] = k;
                        moved = true;
                    }
                }
            }
        }
        return m;
    }

    private double guess(int i, long count) {
        if (count <= 0) return 0;
        long mine = Math.min(count, have[i]);
        return mine * Math.min(value[i], fresh[i]) + times(count - mine, fresh[i]);
    }

    // ---- a busca

    /** Um conjunto de fusões. {@code lack} é o que cada shard ainda precisa; negativo é sobra. */
    private static final class Way {
        final Map<Integer, Long> lack = new TreeMap<>();
        /** Fusão (saída e posição na tabela) para quantas vezes. */
        final Map<Long, Long> does = new TreeMap<>();
        double floor;
        double guess;
        long hash;
        long times;
    }

    private record Next(int out, int at, long times, double floor, double guess) { }

    private Route search(long want) {
        long stop = System.nanoTime() + BUDGET;
        Way start = new Way();
        start.lack.put(goal.shard, want);
        start.floor = times(Math.max(0, want - have[goal.shard]), below());
        start.guess = guess(goal.shard, want);
        PriorityQueue<Way> open = new PriorityQueue<>(Comparator.comparingDouble((Way w) -> w.guess).thenComparingLong(w -> w.times));
        open.add(start);
        Way first = straight(start);
        Set<Long> seen = new HashSet<>(List.of(0L, first.hash));
        // Já vale como resposta: a busca só pode melhorar
        double least = order(first) == null ? NEVER : cost(first);
        Way best = least == NEVER ? null : first;
        if (first != start) open.add(first);
        double cut = NEVER;
        int count = 0;
        while (!open.isEmpty()) {
            Way w = open.poll();
            if (w.floor > least + slack(least)) continue;
            if (count++ > LIMIT || (count & 15) == 0 && System.nanoTime() > stop) {
                cut = Math.min(cut, w.floor);
                for (Way o : open) cut = Math.min(cut, o.floor);
                break;
            }
            double cost = cost(w);
            if (cost < NEVER && (cost < least - slack(least) || best != null && cost <= least + slack(least) && simpler(w, best)) && order(w) != null) {
                least = cost;
                best = w;
            }
            after(w, least);
            cut = Math.min(cut, dropped);
            for (Next x : wide) {
                long hash = w.hash + mix((long) x.out << 32 | x.at) * x.times;
                if (seen.add(hash)) open.add(step(w, x, hash));
            }
        }
        return best == null ? null : route(best, cut >= least - slack(least));
    }

    /** O caminho direto: o que falta de cada shard vem da melhor receita dele, até sobrar só o que se compra ou caça. */
    private Way straight(Way start) {
        Way w = start;
        for (int moves = 0; moves < 2 * n; moves++) {
            int out = -1;
            // O mais caro primeiro: uma receita só usa shards mais baratos que o que ela faz
            for (var e : w.lack.entrySet()) if (how[e.getKey()] >= 0 && e.getValue() > have[e.getKey()] && (out < 0 || fresh[e.getKey()] > fresh[out])) out = e.getKey();
            if (out < 0) break;
            int k = how[out];
            long lack = w.lack.get(out);
            long times = Math.ceilDiv(lack - have[out], (long) table.into[out][k + 2]);
            w = step(w, new Next(out, k, times, 0, 0), w.hash + mix((long) out << 32 | k) * times);
        }
        w.floor = start.floor;
        w.guess = 0;
        for (var e : w.lack.entrySet()) w.guess += guess(e.getKey(), e.getValue());
        return w;
    }

    /** O piso do que falta do próprio shard pedido: o que já é do jogador está fora da conta. */
    private double below() { return have[goal.shard] > 0 ? 0 : floor[goal.shard]; }

    private static double slack(double of) { return of == NEVER ? 0 : SAME * Math.max(1, Math.abs(of)); }

    private double cost(Way w) {
        double sum = 0;
        for (var e : w.lack.entrySet()) sum += cover(e.getKey(), e.getValue());
        return sum;
    }

    /** Empate: menos fusões, depois menos sobras. */
    private static boolean simpler(Way a, Way b) {
        if (a.does.size() != b.does.size()) return a.does.size() < b.does.size();
        if (a.times != b.times) return a.times < b.times;
        return spare(a) < spare(b);
    }

    private static long spare(Way w) { return w.lack.values().stream().mapToLong(v -> Math.max(0, -v)).sum(); }

    private double under(int i, long lack) { return times(lack, floor[i]); }

    /** As melhores fusões seguintes ficam em {@link #wide}; o piso das outras, em {@link #dropped}. */
    private void after(Way w, double least) {
        wide.clear();
        dropped = NEVER;
        Arrays.fill(lacks, 0);
        w.lack.forEach((i, lack) -> lacks[i] = lack);
        for (var e : w.lack.entrySet()) {
            int out = e.getKey();
            long lack = e.getValue();
            if (lack <= 0 || lack <= have[out] && value[out] == 0) continue; // o estoque já cobre de graça
            int[] r = table.into[out];
            for (int k = 0; k < r.length; k += 3) {
                int a = r[k];
                int b = r[k + 1];
                int q = r[k + 2];
                if (fresh[a] == NEVER && have[a] == 0 || fresh[b] == NEVER && have[b] == 0) continue;
                long full = (lack + q - 1) / q;
                int na = needs[a];
                int nb = needs[b];
                long ra = Math.max(0, have[a] - lacks[a]) / na;
                long rb = Math.max(0, have[b] - lacks[b]) / nb;
                tries[0] = 1;
                tries[1] = lack / q;
                tries[2] = full;
                tries[3] = Math.min(ra, rb);
                tries[4] = Math.max(ra, rb);
                tries[5] = Math.ceilDiv(Math.max(0, lack - have[out]), (long) q);
                next:
                for (int t = 0; t < tries.length; t++) {
                    long c = tries[t];
                    if (c < 1 || c > full) continue;
                    for (int o = 0; o < t; o++) if (tries[o] == c) continue next;
                    double low = w.floor + under(out, lack - c * q) - under(out, lack);
                    double say = w.guess + guess(out, lack - c * q) - guess(out, lack);
                    if (a == b) {
                        long la = lacks[a];
                        low += under(a, la + c * (na + nb)) - under(a, la);
                        say += guess(a, la + c * (na + nb)) - guess(a, la);
                    } else {
                        long la = lacks[a];
                        long lb = lacks[b];
                        low += under(a, la + c * na) - under(a, la) + under(b, lb + c * nb) - under(b, lb);
                        say += guess(a, la + c * na) - guess(a, la) + guess(b, lb + c * nb) - guess(b, lb);
                    }
                    if (Double.isNaN(low) || low == NEVER || low > least + slack(least)) continue;
                    if (Double.isNaN(say)) say = NEVER;
                    if (wide.size() == WIDE) {
                        Next worst = wide.peek();
                        if (say > worst.guess || say == worst.guess && c >= worst.times) {
                            dropped = Math.min(dropped, low);
                            continue;
                        }
                        dropped = Math.min(dropped, wide.poll().floor);
                    }
                    wide.add(new Next(out, k, c, low, say));
                }
            }
        }
    }

    private Way step(Way from, Next x, long hash) {
        Way w = new Way();
        w.lack.putAll(from.lack);
        w.does.putAll(from.does);
        int[] r = table.into[x.out];
        w.lack.merge(x.out, -x.times * r[x.at + 2], Long::sum);
        w.lack.merge(r[x.at], x.times * table.shards.get(r[x.at]).need, Long::sum);
        w.lack.merge(r[x.at + 1], x.times * table.shards.get(r[x.at + 1]).need, Long::sum);
        w.does.merge((long) x.out << 32 | x.at, x.times, Long::sum);
        w.floor = x.floor;
        w.guess = x.guess;
        w.hash = hash;
        w.times = from.times + x.times;
        return w;
    }

    private static long mix(long k) {
        k = (k ^ k >>> 30) * 0xbf58476d1ce4e5b9L;
        k = (k ^ k >>> 27) * 0x94d049bb133111ebL;
        return k ^ k >>> 31 | 1;
    }

    // ---- a rota pronta

    /** A ordem em que as fusões cabem no que se tem a cada momento, ou nulo se elas dependem umas das outras em círculo. */
    private List<long[]> order(Way w) {
        long[] now = new long[n];
        w.lack.forEach((i, lack) -> now[i] = have[i] + Math.max(0, lack - have[i]));
        Map<Long, Long> todo = new LinkedHashMap<>(w.does);
        List<long[]> done = new ArrayList<>();
        for (boolean moved = true; moved && !todo.isEmpty(); ) {
            moved = false;
            for (var it = todo.entrySet().iterator(); it.hasNext(); ) {
                var e = it.next();
                int out = (int) (e.getKey() >> 32);
                int at = (int) (long) e.getKey();
                int a = table.into[out][at];
                int b = table.into[out][at + 1];
                int na = table.shards.get(a).need;
                int nb = table.shards.get(b).need;
                long can = a == b ? now[a] / (na + nb) : Math.min(now[a] / na, now[b] / nb);
                can = Math.min(can, e.getValue());
                if (can <= 0) continue;
                now[a] -= can * na;
                now[b] -= can * nb;
                now[out] += can * table.into[out][at + 2];
                if (!done.isEmpty() && done.getLast()[0] == e.getKey()) done.getLast()[1] += can;
                else done.add(new long[] {e.getKey(), can});
                moved = true;
                if (can == e.getValue()) it.remove();
                else e.setValue(e.getValue() - can);
            }
        }
        return todo.isEmpty() ? done : null;
    }

    private Route route(Way w, boolean proven) {
        Map<Integer, Long> buy = new TreeMap<>();
        Map<Integer, Long> used = new TreeMap<>();
        Map<Integer, Long> left = new TreeMap<>();
        double[] pool = new double[n];
        long[] now = new long[n];
        double paid = 0;
        double worth = 0;
        for (var e : w.lack.entrySet()) {
            int i = e.getKey();
            long lack = e.getValue();
            long mine = Math.clamp(lack, 0, have[i]);
            long more = Math.max(0, lack - have[i]);
            if (more > 0) buy.put(i, more);
            double cost = purse.buys ? price(i, more) : 0;
            paid += cost;
            if (i != goal.shard && mine > 0) {
                used.put(i, mine);
                if (purse.buys) worth += purse.rates.sell(table.shards.get(i).id, mine);
            }
            if (lack < 0) left.put(i, -lack);
            now[i] = mine + more;
            pool[i] = cost;
        }
        List<Step> steps = new ArrayList<>();
        for (long[] s : order(w)) {
            int out = (int) (s[0] >> 32);
            int at = (int) s[0];
            int a = table.into[out][at];
            int b = table.into[out][at + 1];
            int q = table.into[out][at + 2];
            double cost = take(pool, now, a, s[1] * table.shards.get(a).need) + take(pool, now, b, s[1] * table.shards.get(b).need);
            pool[out] += cost;
            now[out] += s[1] * q;
            steps.add(new Step(a, b, out, q, s[1], cost));
        }
        return new Route(steps, buy, used, left, paid, worth, proven);
    }

    private static double take(double[] pool, long[] now, int i, long count) {
        double part = now[i] <= 0 ? 0 : pool[i] * Math.min(1, count / (double) now[i]);
        pool[i] -= part;
        now[i] -= count;
        return part;
    }
}
