package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Quais baús abrir, em todas as corridas guardadas, para sobrar o máximo sem passar do dinheiro nem das chaves que o jogador tem.
 * A conta é exata: olhar só o melhor baú de cada corrida, ou o de melhor proporção, dá respostas piores.
 */
public final class ChestPlan {
    /** A chave do segundo baú das Catacombs, e as cinco do Kuudra. */
    public static final int KEYS = 6;
    public static final int DUNGEON_KEY = 0;
    /** Mais combinações do que isto ao mesmo tempo e a conta deixa de ser exata. */
    private static final int MOST = 60_000;
    private static final int FEW = 600;
    private static final int[] NONE = new int[KEYS];

    /** Um baú que dá para abrir. As moedas são inteiras. @param margin o que sobra depois das moedas e da reposição da chave dele @param key o tipo da chave, ou -1 */
    public record Offer(String chest, long spend, long margin, int key) { }

    /** Uma das escolhas de uma corrida: um baú, ou dois quando a chave permite. */
    public record Pick(List<String> chests, long spend, long margin, int[] keys) {
        private int used() { return Arrays.stream(keys).sum(); }
    }

    /** @param until quando ela expira, ou zero se não se sabe */
    public record Run(String id, long until, List<Pick> picks) { }

    public record Step(String run, Pick pick) { }

    /** @param exact falso se a conta foi cortada por tempo ou tamanho */
    public record Plan(List<Step> steps, long spend, long margin, boolean exact) { }

    private static final class State {
        private final long spend;
        private final long margin;
        private final int[] keys;
        private final int used;
        /** As corridas escolhidas, a primeira no bit mais alto: no empate vale quem vence antes. */
        private final long early;
        private final State from;
        private final int run;
        private final Pick pick;

        private State(long spend, long margin, int[] keys, int used, long early, State from, int run, Pick pick) {
            this.spend = spend;
            this.margin = margin;
            this.keys = keys;
            this.used = used;
            this.early = early;
            this.from = from;
            this.run = run;
            this.pick = pick;
        }
    }

    /** O melhor primeiro: mais margem, menos gasto, menos chaves, o que vence antes. */
    private static final Comparator<State> BEST = Comparator.comparingLong((State s) -> -s.margin).thenComparingLong(s -> s.spend).thenComparingInt(s -> s.used)
            .thenComparing((a, b) -> Long.compareUnsigned(b.early, a.early));

    private ChestPlan() { }

    /**
     * As escolhas de uma corrida das Catacombs.
     * @param opened um baú dela já foi aberto: agora só com a chave, e só mais um
     * @param keyPrice quanto custa repor a chave do segundo baú; negativo se ela não pode ser usada
     */
    public static List<Pick> dungeon(List<Offer> offers, boolean opened, long keyPrice) {
        List<Pick> all = new ArrayList<>();
        for (int i = 0; i < offers.size(); i++) {
            Offer a = offers.get(i);
            if (opened) {
                if (keyPrice >= 0) all.add(new Pick(List.of(a.chest), a.spend, a.margin - keyPrice, one(DUNGEON_KEY)));
                continue;
            }
            all.add(new Pick(List.of(a.chest), a.spend, a.margin, new int[KEYS]));
            if (keyPrice < 0) continue;
            for (int j = i + 1; j < offers.size(); j++) {
                Offer b = offers.get(j);
                List<String> both = a.margin >= b.margin ? List.of(a.chest, b.chest) : List.of(b.chest, a.chest);
                all.add(new Pick(both, a.spend + b.spend, a.margin + b.margin - keyPrice, one(DUNGEON_KEY)));
            }
        }
        return all;
    }

    /** No Kuudra é um baú só, o de graça ou o pago com a chave do tier. */
    public static List<Pick> kuudra(List<Offer> offers, boolean opened) {
        return opened ? List.of() : offers.stream().map(o -> new Pick(List.of(o.chest), o.spend, o.margin, o.key < 0 ? new int[KEYS] : one(o.key))).toList();
    }

    private static int[] one(int key) {
        int[] keys = new int[KEYS];
        keys[key] = 1;
        return keys;
    }

    /** @param have quantas chaves de cada tipo o jogador tem agora @param limit em milissegundos */
    public static Plan solve(List<Run> all, long budget, int[] have, long limit) {
        int[] stock = Arrays.stream(have).map(n -> Math.clamp(n, 0, all.size())).toArray();
        long stop = System.nanoTime() + limit * 1_000_000;
        List<Run> runs = all.stream().sorted(Comparator.comparingLong((Run r) -> r.until <= 0 ? Long.MAX_VALUE : r.until).thenComparing(Run::id)).toList();
        List<List<Pick>> picks = new ArrayList<>();
        for (Run r : runs) picks.add(useful(r.picks, budget, stock));
        long[] price = prices(picks, budget, stock);
        Hope[] rest = new Hope[runs.size() + 1];
        for (int i = 0; i <= runs.size(); i++) rest[i] = new Hope(picks.subList(i, runs.size()), price, stock);
        // Uma primeira conta, estreita, já dá quase a resposta; com ela a exata descarta quase tudo
        Plan rough = walk(runs, picks, rest, budget, stock, greedy(picks, budget, stock), FEW, stop);
        return rough.exact ? rough : walk(runs, picks, rest, budget, stock, rough.margin, MOST, stop);
    }

    private static Plan walk(List<Run> runs, List<List<Pick>> picks, Hope[] rest, long budget, int[] stock, long floor, int width, long stop) {
        List<State> states = List.of(new State(0, 0, new int[KEYS], 0, 0, null, -1, null));
        boolean exact = true;
        for (int i = 0; i < runs.size(); i++) {
            if (picks.get(i).isEmpty()) continue;
            List<State> next = new ArrayList<>(states);
            long bit = i < 64 ? 1L << 63 - i : 0;
            for (Pick p : picks.get(i)) {
                for (State s : states) {
                    if (s.spend + p.spend > budget || !fits(s.keys, p.keys, stock)) continue;
                    long margin = s.margin + p.margin;
                    if (margin + rest[i + 1].most(budget - s.spend - p.spend, s.keys, p.keys) < floor) continue;
                    int[] keys = s.keys;
                    if (p.used() > 0) {
                        keys = s.keys.clone();
                        for (int k = 0; k < KEYS; k++) keys[k] += p.keys[k];
                    }
                    next.add(new State(s.spend + p.spend, margin, keys, s.used + p.used(), s.early | bit, s, i, p));
                }
            }
            Hope left = rest[i + 1];
            long need = floor;
            next.removeIf(s -> s.margin + left.most(budget - s.spend, s.keys, NONE) < need);
            states = front(next);
            boolean late = System.nanoTime() > stop;
            int most = late ? Math.min(width, 200) : width;
            if (states.size() > most) {
                exact = false;
                states = thin(states, most);
            }
        }
        State best = states.stream().min(BEST).orElseThrow();
        List<Step> steps = new ArrayList<>();
        for (State s = best; s.pick != null; s = s.from) steps.add(new Step(runs.get(s.run).id, s.pick));
        // Primeiro o que mais rende: se o jogador parar no meio, parou no melhor
        steps.sort(Comparator.comparingLong((Step s) -> -s.pick.margin).thenComparing(Step::run));
        return new Plan(List.copyOf(steps), best.spend, best.margin, exact);
    }

    /** Só as que valem mais do que pular, cabem no orçamento, e não têm outra melhor em tudo. */
    private static List<Pick> useful(List<Pick> picks, long budget, int[] stock) {
        List<Pick> all = picks.stream().filter(p -> p.margin > 0 && p.spend <= budget && fits(new int[KEYS], p.keys, stock)).toList();
        List<Pick> kept = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            Pick p = all.get(i);
            boolean worse = false;
            for (int j = 0; j < all.size() && !worse; j++) {
                Pick o = all.get(j);
                worse = i != j && o.spend <= p.spend && o.margin >= p.margin && within(o.keys, p.keys) && (j < i || o.spend < p.spend || o.margin > p.margin || o.used() < p.used());
            }
            if (!worse) kept.add(p);
        }
        return kept;
    }

    private static long charge(Pick p, long[] price) {
        long sum = 0;
        for (int k = 0; k < KEYS; k++) sum += price[k] * p.keys[k];
        return sum;
    }

    /** O preço de cada chave que deixa o limite mais perto da resposta. Qualquer preço dá um limite certo; o melhor só corta mais. */
    private static long[] prices(List<List<Pick>> picks, long budget, int[] stock) {
        long[] price = new long[KEYS];
        for (int k = 0; k < KEYS; k++) {
            int key = k;
            long high = picks.stream().flatMap(List::stream).filter(p -> p.keys[key] > 0).mapToLong(Pick::margin).max().orElse(0);
            long low = 0;
            for (int i = 0; i < 24 && high - low > 1; i++) {
                long a = low + (high - low) / 3;
                long b = high - (high - low) / 3;
                price[k] = a;
                long first = new Hope(picks, price, stock).most(budget, NONE, NONE);
                price[k] = b;
                long second = new Hope(picks, price, stock).most(budget, NONE, NONE);
                if (first <= second) high = b;
                else low = a;
            }
            price[k] = low;
        }
        return price;
    }

    /** O máximo que as corridas que faltam ainda poderiam somar com um dinheiro, se desse para abrir um pedaço de baú. Nunca é menos que o possível de verdade. */
    private static final class Hope {
        private final long[] spend;
        private final long[] margin;

        private final long[] price;
        private final int[] stock;

        /** @param price quanto vale cada chave na conta: cobrar por elas e devolver as que sobram não muda o máximo para menos */
        private Hope(List<List<Pick>> picks, long[] price, int[] stock) {
            this.price = price;
            this.stock = stock;
            List<long[]> steps = new ArrayList<>();
            for (List<Pick> group : picks) {
                List<Pick> all = group.stream().map(p -> new Pick(p.chests, p.spend, p.margin - charge(p, price), p.keys)).sorted(Comparator.comparingLong(Pick::spend).thenComparingLong(p -> -p.margin)).toList();
                long s = 0;
                long m = 0;
                while (true) {
                    long[] best = null;
                    for (Pick p : all) {
                        long ds = p.spend - s;
                        long dm = p.margin - m;
                        if (dm <= 0 || ds < 0) continue;
                        if (best == null || steeper(dm, ds, best[1], best[0])) best = new long[] {ds, dm};
                    }
                    if (best == null) break;
                    steps.add(best);
                    s += best[0];
                    m += best[1];
                }
            }
            steps.sort((a, b) -> steeper(a[1], a[0], b[1], b[0]) ? -1 : steeper(b[1], b[0], a[1], a[0]) ? 1 : 0);
            spend = new long[steps.size() + 1];
            margin = new long[steps.size() + 1];
            for (int i = 0; i < steps.size(); i++) {
                spend[i + 1] = spend[i] + steps.get(i)[0];
                margin[i + 1] = margin[i] + steps.get(i)[1];
            }
        }

        /** Quem rende mais por moeda; no empate, quem é maior, para o passo seguinte não voltar atrás. */
        private static boolean steeper(long dm, long ds, long than, long over) {
            int by = Double.compare(ds == 0 ? Double.POSITIVE_INFINITY : (double) dm / ds, over == 0 ? Double.POSITIVE_INFINITY : (double) than / over);
            return by != 0 ? by > 0 : dm > than;
        }

        private long most(long money, int[] used, int[] more) {
            long back = 0;
            for (int k = 0; k < KEYS; k++) back += price[k] * (stock[k] - used[k] - more[k]);
            return back + most(money);
        }

        private long most(long money) {
            int low = 0;
            int high = spend.length - 1;
            while (low < high) {
                int mid = (low + high + 1) >>> 1;
                if (spend[mid] <= money) low = mid;
                else high = mid - 1;
            }
            if (low == spend.length - 1) return margin[low];
            return margin[low] + (long) Math.ceil((double) (margin[low + 1] - margin[low]) * (money - spend[low]) / (spend[low + 1] - spend[low])) + 1;
        }
    }

    /** Uma resposta possível, para descartar cedo o que nunca chegaria nela. */
    private static long greedy(List<List<Pick>> picks, long budget, int[] stock) {
        long best = 0;
        for (int way = 0; way < 2; way++) {
            boolean ratio = way == 0;
            record One(int run, Pick pick) { }
            List<One> all = new ArrayList<>();
            for (int i = 0; i < picks.size(); i++) for (Pick p : picks.get(i)) all.add(new One(i, p));
            all.sort(Comparator.comparingDouble(o -> -(ratio ? (double) o.pick.margin / Math.max(1, o.pick.spend) : o.pick.margin)));
            boolean[] done = new boolean[picks.size()];
            int[] keys = new int[KEYS];
            long spend = 0;
            long margin = 0;
            for (One o : all) {
                if (done[o.run] || spend + o.pick.spend > budget || !fits(keys, o.pick.keys, stock)) continue;
                done[o.run] = true;
                spend += o.pick.spend;
                margin += o.pick.margin;
                for (int k = 0; k < KEYS; k++) keys[k] += o.pick.keys[k];
            }
            best = Math.max(best, margin);
        }
        return best;
    }

    private static boolean fits(int[] have, int[] more, int[] stock) {
        for (int k = 0; k < KEYS; k++) if (more[k] > 0 && have[k] + more[k] > stock[k]) return false;
        return true;
    }

    private static boolean within(int[] less, int[] more) {
        for (int k = 0; k < KEYS; k++) if (less[k] > more[k]) return false;
        return true;
    }

    /** Tira quem gasta mais, ou usa mais chaves, sem render mais. */
    private static List<State> front(List<State> all) {
        all.sort(Comparator.comparingLong((State s) -> s.spend).thenComparing(BEST));
        List<State> kept = new ArrayList<>();
        /* Para cada conjunto de chaves já visto, o melhor de quem gastou até aqui. */
        List<State> tops = new ArrayList<>();
        for (State s : all) {
            boolean worse = false;
            int same = -1;
            for (int i = 0; i < tops.size() && !worse; i++) {
                State t = tops.get(i);
                if (Arrays.equals(t.keys, s.keys)) same = i;
                worse = t.margin >= s.margin && within(t.keys, s.keys);
            }
            if (worse) continue;
            kept.add(s);
            if (same >= 0) tops.set(same, s);
            else tops.add(s);
        }
        return kept;
    }

    /** Corta espalhado pelos gastos, sem nunca perder a melhor até aqui. */
    private static List<State> thin(List<State> all, int most) {
        List<State> some = new ArrayList<>();
        double step = (double) all.size() / most;
        for (int i = 0; i < most; i++) some.add(all.get((int) (i * step)));
        State best = all.stream().min(BEST).orElseThrow();
        if (!some.contains(best)) some.add(best);
        return some;
    }
}
