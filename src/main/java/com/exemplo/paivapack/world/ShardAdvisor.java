package com.exemplo.paivapack.world;

import com.exemplo.paivapack.core.Attributes;
import com.exemplo.paivapack.core.Fusion;
import com.exemplo.paivapack.core.Later;
import com.exemplo.paivapack.core.ShardBudget;
import com.exemplo.paivapack.core.ShardBudget.Cart;
import com.exemplo.paivapack.core.ShardBudget.Choice;
import com.exemplo.paivapack.core.ShardEffects;
import com.exemplo.paivapack.core.ShardEffects.Effect;
import com.exemplo.paivapack.core.ShardGoals.Goal;
import com.exemplo.paivapack.core.ShardStock;
import com.exemplo.paivapack.core.ShardStock.Book;
import com.exemplo.paivapack.core.Visits;
import com.exemplo.paivapack.inventory.Market;
import com.exemplo.paivapack.inventory.Trade;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** O que melhorar com o dinheiro que há: junta os níveis, o estoque e os preços, e faz a conta fora do jogo. Nunca compra nem funde. */
public final class ShardAdvisor {
    /** @param often contar o que só vale parte do tempo @param mine só com o que já está guardado @param fuse pode fundir @param keep respeitar as reservas */
    public record Ask(Goal goal, long budget, boolean often, boolean mine, boolean fuse, boolean keep) { }

    /** @param per ganho por nível @param note a condição, como o jogo escreve @param known o nível dele já foi visto no jogo @param steps os níveis seguintes, do menor ao maior */
    public record Line(Attributes.Shard shard, int level, double per, String note, boolean known, List<Choice> steps) {
        /** O nível mais alto que cabe sozinho no orçamento; nulo se nem o próximo cabe. */
        public Choice most(long budget) { return steps.stream().filter(c -> c.possible() && c.cost() <= budget).reduce((a, b) -> b).orElse(null); }

        public Choice next() { return steps.isEmpty() ? null : steps.getFirst(); }
    }

    /**
     * @param cart   o que fazer @param steps as fusões, na ordem @param buy tudo o que comprar, já somado @param used o que sai do estoque @param spare o que as fusões fazem a mais
     * @param aside  atributos desta meta que dependem de algo e ficaram fora da conta @param done os que já estão no nível 10
     * @param priced os preços já tinham chegado
     */
    public record Advice(Ask ask, List<Line> lines, Cart cart, List<Fusion.Step> steps, Map<String, Long> buy, Map<String, Long> used, Map<String, Long> spare, List<Attributes.Shard> aside, int done, boolean priced, boolean alone) { }

    private record Joint(long cost, List<Fusion.Step> steps, Map<String, Long> buy, Map<String, Long> used, Map<String, Long> spare) { }

    private static final Later<Advice> work = new Later<>();

    private ShardAdvisor() { }

    /** A resposta deste pedido, ou nula enquanto a conta não sai. */
    public static Advice ask(Ask ask) {
        Book b = ShardKeeper.BOOK.get();
        Map<String, Long> own = ShardStock.copy(b.own);
        Map<String, Long> kept = ShardStock.copy(b.kept);
        Map<String, Integer> level = new HashMap<>(b.level), next = new HashMap<>(b.next);
        Map<String, Double> seen = new HashMap<>(b.per);
        boolean alone = Trade.alone();
        Visits.Rates rates = ShardKeeper.rates();
        Object prices = Market.prices();
        record Key(Ask ask, Map<String, Long> own, Map<String, Long> kept, Map<String, Integer> level, Map<String, Integer> next, Map<String, Double> seen, boolean alone, Object prices) { }
        Advice now = work.ask(new Key(ask, own, kept, level, next, seen, alone, prices), () -> make(ask, own, kept, level, next, seen, alone, prices != null, rates));
        return work.fresh() ? now : null;
    }

    static Advice make(Ask ask, Map<String, Long> own, Map<String, Long> kept, Map<String, Integer> level, Map<String, Integer> next, Map<String, Double> seen, boolean alone, boolean priced, Visits.Rates rates) {
        Fusion.Table table = ShardKeeper.table();
        int n = table.shards().size();
        long[] mine = new long[n];
        long[] safe = new long[n];
        for (int i = 0; i < n; i++) {
            mine[i] = own.getOrDefault(table.shards().get(i).id(), 0L);
            safe[i] = ask.keep ? kept.getOrDefault(table.shards().get(i).id(), 0L) : 0;
        }
        boolean buys = !alone && !ask.mine;
        List<Line> lines = new ArrayList<>();
        List<Attributes.Shard> aside = new ArrayList<>();
        int done = 0;
        for (int i = 0; i < n; i++) {
            String id = table.shards().get(i).id();
            Attributes.Shard shard = Attributes.named(table.shards().get(i).name());
            if (shard == null) continue;
            double per = 0;
            String note = "";
            boolean depends = false;
            for (Effect e : ShardEffects.of(id)) {
                double one = ask.goal.counts(e, ask.often);
                if (one > 0 && seen.containsKey(id) && ShardEffects.of(id).size() == 1) one = seen.get(id);
                per += one;
                if (one > 0) note = ask.goal.note(e);
                depends |= ask.goal.depends(e, ask.often);
            }
            if (per <= 0) {
                if (depends) aside.add(shard);
                continue;
            }
            int now = level.getOrDefault(id, 0);
            if (now >= Attributes.MAX) {
                done++;
                continue;
            }
            List<Choice> steps = new ArrayList<>();
            for (int to = now + 1; to <= Attributes.MAX; to++) {
                long need = Attributes.toLevel(shard, now, next.getOrDefault(id, 0), to);
                Joint one = joint(table, List.of(new Choice(id, now, to, need, 0, 0)), mine, safe, buys, ask.fuse, rates);
                steps.add(new Choice(id, now, to, need, per * (to - now), one == null ? -1 : one.cost));
                if (one == null || one.cost > ask.budget) break; // o próximo já não cabe, e os depois dele menos ainda
            }
            lines.add(new Line(shard, now, per, note, level.containsKey(id) || next.containsKey(id), List.copyOf(steps)));
        }
        lines.sort(Comparator.comparing((Line l) -> l.shard.name()));
        // Só comprar pronto não mexe no estoque de mais ninguém: aí a soma é exata
        boolean apart = !ask.fuse;
        Cart cart = ShardBudget.best(lines.stream().map(Line::steps).toList(), ask.budget, picks -> {
            Joint all = joint(table, picks, mine, safe, buys, ask.fuse, rates);
            return all == null ? -1 : all.cost;
        }, apart);
        Joint all = joint(table, cart.picks(), mine, safe, buys, ask.fuse, rates);
        return new Advice(ask, lines, cart, all == null ? List.of() : all.steps, all == null ? Map.of() : all.buy, all == null ? Map.of() : all.used, all == null ? Map.of() : all.spare, aside, done, priced, alone);
    }

    /** A sobra de uma fusão entra na seguinte antes do que estava guardado. */
    private static void spend(int shard, long many, Map<Integer, Long> used, Map<Integer, Long> spare) {
        long again = Math.min(many, spare.getOrDefault(shard, 0L));
        if (again > 0) spare.computeIfPresent(shard, (k, left) -> left > again ? left - again : null);
        if (many > again) used.merge(shard, many - again, Long::sum);
    }

    /** Todos os pedidos em sequência, com o que cada um gastou ou deixou sobrar. Nulo se algum não tem como. */
    private static Joint joint(Fusion.Table table, List<Choice> picks, long[] own, long[] kept, boolean buys, boolean fuse, Visits.Rates rates) {
        long[] have = own.clone();
        Map<Integer, Long> buy = new TreeMap<>();
        Map<Integer, Long> used = new TreeMap<>();
        Map<Integer, Long> spare = new TreeMap<>();
        List<Fusion.Step> steps = new ArrayList<>();
        for (Choice c : picks) {
            Integer at = table.byId().get(c.id());
            if (at == null) return null;
            long[] now = have.clone();
            now[at] = Math.max(0, have[at] - kept[at]);
            long free = Math.min(c.need(), now[at]);
            Fusion.Route r;
            if (free == c.need()) r = null;
            else if (fuse) r = Fusion.solve(table, new Fusion.Goal(at, c.need(), false, false), new Fusion.Purse(now, kept, buys, rates)).best();
            else r = buys ? new Fusion.Route(List.of(), Map.of(at, c.need() - free), Map.of(), Map.of(), 0, 0, false) : null;
            if (r == null && free < c.need() || r != null && !buys && r.hunted() > 0) return null;
            // A última fusão pode fazer mais do que falta: aí sai menos do que estava guardado
            long made = 0;
            if (r != null) for (Fusion.Step s : r.steps()) made += s.times() * ((s.out() == at ? s.yields() : 0) - (s.a() == at ? table.shards().get(at).need() : 0) - (s.b() == at ? table.shards().get(at).need() : 0));
            long taken = r == null ? free : Math.clamp(c.need() - r.buy().getOrDefault(at, 0L) - made, 0, free);
            have[at] -= taken;
            if (taken > 0) spend(at, taken, used, spare);
            if (r != null) {
                steps.addAll(r.steps());
                r.buy().forEach((i, many) -> buy.merge(i, many, Long::sum));
                r.used().forEach((i, many) -> {
                    if (i != at) {
                        have[i] -= many;
                        spend(i, many, used, spare);
                    }
                });
                r.left().forEach((i, many) -> {
                    if (i != at) have[i] += many;
                    if (many > 0) spare.merge(i, many, Long::sum);
                });
            }
        }
        double cost = 0;
        Map<String, Long> bought = new TreeMap<>();
        for (var e : buy.entrySet()) {
            String id = table.shards().get(e.getKey()).id();
            double price = rates.buy(id, e.getValue()); // a quantidade inteira de uma vez: ela consome as ofertas em fila
            if (price <= 0) return null;
            cost += price;
            bought.put(id, e.getValue());
        }
        if (Arrays.stream(have).anyMatch(v -> v < 0) || cost > Long.MAX_VALUE / 4D) return null;
        Map<String, Long> spent = new TreeMap<>();
        used.forEach((i, many) -> spent.put(table.shards().get(i).id(), many));
        Map<String, Long> extra = new TreeMap<>();
        spare.forEach((i, many) -> extra.put(table.shards().get(i).id(), many));
        return new Joint((long) Math.ceil(cost), steps, bought, spent, extra);
    }
}
