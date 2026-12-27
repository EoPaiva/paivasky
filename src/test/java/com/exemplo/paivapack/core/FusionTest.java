package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.Fusion.Answer;
import com.exemplo.paivapack.core.Fusion.Goal;
import com.exemplo.paivapack.core.Fusion.Purse;
import com.exemplo.paivapack.core.Fusion.Route;
import com.exemplo.paivapack.core.Fusion.Table;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

class FusionTest {
    /** Quantas vezes a enumeração repete cada fusão. */
    private static final int MOST = 9;

    private static Table real() {
        try (var in = FusionTest.class.getResourceAsStream("/assets/paivapack/dados/fusoes.txt")) {
            return Table.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Preço fixo por unidade, 10% a menos na venda; zero é sem preço. */
    private static Visits.Rates rates(Table t, double... each) {
        return new Visits.Rates() {
            @Override
            public double buy(String id, long n) { return each[t.byId().get(id)] * n; }

            @Override
            public double sell(String id, long n) { return each[t.byId().get(id)] * n * 0.9; }
        };
    }

    private static Purse purse(Table t, long[] own, long[] kept, double... each) { return new Purse(own, kept, true, rates(t, each)); }

    /** S1: dois ramos gastam quatro X cada. */
    private static final Table BRANCHES = Table.parse("S|X|X|4|1\nS|P|P|1|1\nS|Q|Q|1|1\nS|A|A|1|0\nS|B|B|1|0\nS|G|G|1|0\nF|3|1|0>1\nF|4|1|0>2\nF|5|1|3>4");

    @Test
    void twoBranchesShareTheStock() {
        double[] price = {10, 1, 1, 0, 0, 0};
        Route r = Fusion.solve(BRANCHES, new Goal(5, 1, false, false), purse(BRANCHES, new long[] {5, 1, 1, 0, 0, 0}, new long[6], price)).best();
        assertEquals(Map.of(0, 3L), r.buy());
        assertEquals(30, r.paid());
        assertEquals(5, r.used().get(0));
        assertTrue(r.proven());
        assertEquals(5, r.steps().getLast().out());
        r = Fusion.solve(BRANCHES, new Goal(5, 1, false, false), purse(BRANCHES, new long[] {5, 1, 1, 0, 0, 0}, new long[] {2, 0, 0, 0, 0, 0}, price)).best();
        assertEquals(Map.of(0, 5L), r.buy());
        assertEquals(3, r.used().get(0));
    }

    /** S2: uma fusão e uma compra custam menos que só comprar ou só fundir. */
    @Test
    void theMixBeatsBoth() {
        Table t = Table.parse("S|A|A|1|0\nS|B|B|1|0\nS|Y|Y|1|0\nF|2|2|0>1");
        Answer a = Fusion.solve(t, new Goal(2, 3, false, false), purse(t, new long[3], new long[3], 50_000, 30_000, 45_000));
        assertEquals(125_000, a.best().paid());
        assertEquals(1, a.best().fusions());
        assertEquals(Map.of(0, 1L, 1, 1L, 2, 1L), a.best().buy());
        assertTrue(a.best().proven());
        assertEquals(135_000, a.ready().paid());
        assertEquals(160_000, a.fused().paid());
        assertEquals(Map.of(2, 1L), a.fused().left());
    }

    /** S3: a mesma dupla faz Y ou Z; escolher Y não cria Z, e um bônus que dobrou tira os passos que sobraram. */
    @Test
    void oneOutputPerFusion() {
        Table t = Table.parse("S|A|A|1|0\nS|B|B|1|0\nS|Y|Y|1|0\nS|Z|Z|1|0\nS|G|G|1|0\nF|2|1|0>1\nF|3|1|0>1\nF|4|1|2>3");
        Route r = Fusion.solve(t, new Goal(4, 1, false, false), purse(t, new long[5], new long[5], 10, 10, 0, 0, 0)).best();
        assertEquals(3, r.fusions());
        assertEquals(40, r.paid());
        Route before = Fusion.solve(t, new Goal(2, 4, false, false), purse(t, new long[] {4, 4, 0, 0, 0}, new long[5], 10, 10, 0, 0, 0)).best();
        assertEquals(4, before.fusions());
        // A primeira fusão dobrou: saíram dois
        Route after = Fusion.solve(t, new Goal(2, 4, false, false), purse(t, new long[] {3, 3, 2, 0, 0}, new long[5], 10, 10, 0, 0, 0)).best();
        assertEquals(2, after.fusions());
    }

    /** S4: sem comprar, só o que dá para caçar; um círculo sem origem fica bloqueado. */
    @Test
    void ironmanAndCycles() {
        Table t = Table.parse("S|A|A|1|1\nS|B|B|1|0\nS|C|C|1|0\nF|1|2|0>2\nF|2|2|0>1");
        Purse iron = new Purse(new long[3], new long[3], false, rates(t, 1, 1, 1));
        Answer a = Fusion.solve(t, new Goal(1, 2, false, false), iron);
        assertNull(a.best());
        assertNull(a.ready());
        // Com um C para começar, o círculo já se sustenta
        Answer b = Fusion.solve(t, new Goal(1, 2, false, false), new Purse(new long[] {0, 0, 1}, new long[3], false, rates(t, 1, 1, 1)));
        assertEquals(Map.of(0, 1L), b.best().buy());
        assertEquals(1, b.best().hunted());
        assertEquals(0, b.best().paid());
        // Podendo comprar, o mesmo círculo tem saída
        assertEquals(2, Fusion.solve(t, new Goal(1, 2, false, false), purse(t, new long[3], new long[3], 1, 0, 1)).best().paid());
    }

    /** Os dois objetivos fazem contas diferentes: usar o que é seu custa zero agora, mas não custa zero no total. */
    @Test
    void spendingNowIsNotTheTotalCost() {
        Table t = Table.parse("S|A|A|1|0\nS|B|B|1|0\nS|C|C|1|0\nS|Y|Y|1|0\nF|3|1|0>1\nF|3|1|2>2");
        long[] own = {1, 1, 0, 0};
        double[] price = {100, 100, 20, 0};
        Route now = Fusion.solve(t, new Goal(3, 1, false, false), purse(t, own, new long[4], price)).best();
        assertEquals(0, now.paid());
        assertEquals(180, now.worth());
        Route total = Fusion.solve(t, new Goal(3, 1, false, true), purse(t, own, new long[4], price)).best();
        assertEquals(40, total.paid());
        assertEquals(0, total.worth());
    }

    @Test
    void haveOrMakeMore() {
        Table t = Table.parse("S|A|A|1|0\nS|B|B|1|0\nS|Y|Y|1|0\nF|2|1|0>1");
        Purse p = purse(t, new long[] {0, 0, 3}, new long[3], 1, 1, 0);
        assertEquals(1, Fusion.solve(t, new Goal(2, 4, false, false), p).need());
        assertEquals(4, Fusion.solve(t, new Goal(2, 4, true, false), p).best().fusions());
        assertEquals(0, Fusion.solve(t, new Goal(2, 3, false, false), p).need());
    }

    /** A busca contra todas as combinações, em tabelas pequenas sorteadas. */
    @Test
    void sameAsTryingEverything() {
        Random dice = new Random(11);
        int proven = 0;
        for (int round = 0; round < 400; round++) {
            int n = 5;
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < n; i++) text.append("S|").append((char) ('A' + i)).append("|x|").append(1 + dice.nextInt(3)).append('|').append(dice.nextInt(2)).append('\n');
            int made = 1 + dice.nextInt(4);
            for (int i = 0; i < made; i++) {
                int out = dice.nextInt(n);
                int a = dice.nextInt(n);
                int b = dice.nextInt(n);
                if (a != out && b != out) text.append("F|").append(out).append('|').append(1 + dice.nextInt(2)).append('|').append(Math.min(a, b)).append('>').append(Math.max(a, b)).append('\n');
            }
            Table t = Table.parse(text.toString());
            long[] own = new long[n];
            long[] kept = new long[n];
            double[] price = new double[n];
            for (int i = 0; i < n; i++) {
                own[i] = dice.nextInt(6);
                kept[i] = dice.nextInt(3) == 0 ? dice.nextInt((int) own[i] + 1) : 0;
                price[i] = dice.nextInt(4) == 0 ? 0 : 1 + dice.nextInt(40);
            }
            int target = dice.nextInt(n);
            boolean worth = dice.nextBoolean();
            Purse p = new Purse(own, kept, dice.nextInt(4) > 0, rates(t, price));
            Goal g = new Goal(target, own[target] + 1 + dice.nextInt(3), false, worth);
            double all = everything(t, g, p);
            Route r = Fusion.solve(t, g, p).best();
            String what = "rodada " + round + "\n" + text + Arrays.toString(own) + Arrays.toString(kept) + Arrays.toString(price) + g + p.buys() + " " + r;
            if (all == Double.POSITIVE_INFINITY) {
                assertTrue(r == null || r.steps().stream().anyMatch(s -> s.times() > MOST), what);
                continue;
            }
            assertNotNull(r, what);
            double mine = !p.buys() ? r.hunted() : r.paid() + (worth ? r.worth() : 0);
            valid(t, g, p, r, what);
            if (r.steps().stream().anyMatch(s -> s.times() > MOST)) assertTrue(mine <= all + 1e-6, what); // além do que a enumeração alcança
            else if (r.proven()) {
                proven++;
                assertEquals(all, mine, 1e-6, what);
            } else assertTrue(mine >= all - 1e-6, what);
        }
        assertTrue(proven > 200, "provadas: " + proven);
    }

    /** Refaz a rota passo a passo: nada fica negativo, o protegido não é tocado e a meta é cumprida. */
    private static void valid(Table t, Goal g, Purse p, Route r, String what) {
        long[] now = p.own().clone();
        r.buy().forEach((i, c) -> now[i] += c);
        for (var s : r.steps()) {
            now[s.a()] -= s.times() * t.shards().get(s.a()).need();
            now[s.b()] -= s.times() * t.shards().get(s.b()).need();
            for (int i = 0; i < now.length; i++) assertTrue(now[i] >= (i == g.shard() ? 0 : p.kept()[i]), what);
            now[s.out()] += s.times() * s.yields();
            assertEquals(t.yields(s.a(), s.b(), s.out()), s.yields(), what);
        }
        assertTrue(now[g.shard()] >= g.count(), what);
    }

    private static double everything(Table t, Goal g, Purse p) {
        List<int[]> all = new java.util.ArrayList<>();
        for (int out = 0; out < t.into().length; out++) for (int k = 0; k < t.into()[out].length; k += 3) all.add(new int[] {t.into()[out][k], t.into()[out][k + 1], out, t.into()[out][k + 2]});
        double best = Double.POSITIVE_INFINITY;
        int[] c = new int[all.size()];
        while (true) {
            best = Math.min(best, price(t, g, p, all, c));
            int i = 0;
            while (i < c.length && ++c[i] > MOST) c[i++] = 0;
            if (i == c.length) return best;
        }
    }

    private static double price(Table t, Goal g, Purse p, List<int[]> all, int[] c) {
        int n = t.shards().size();
        long[] lack = new long[n];
        lack[g.shard()] = g.count();
        for (int i = 0; i < c.length; i++) {
            int[] r = all.get(i);
            lack[r[0]] += (long) c[i] * t.shards().get(r[0]).need();
            lack[r[1]] += (long) c[i] * t.shards().get(r[1]).need();
            lack[r[2]] -= (long) c[i] * r[3];
        }
        double sum = 0;
        long[] now = new long[n];
        for (int i = 0; i < n; i++) {
            long have = i == g.shard() ? p.own()[i] : p.own()[i] - p.kept()[i];
            long mine = Math.clamp(lack[i], 0, have);
            long more = Math.max(0, lack[i] - have);
            now[i] = have + more;
            if (more > 0) {
                double cost = p.buys() ? p.rates().buy(t.shards().get(i).id(), more) : t.shards().get(i).hunt() ? more : 0;
                if (cost <= 0) return Double.POSITIVE_INFINITY;
                sum += cost;
            }
            if (g.worth() && p.buys() && i != g.shard()) sum += p.rates().sell(t.shards().get(i).id(), 1) * mine;
        }
        int[] todo = c.clone();
        for (boolean moved = true; moved; ) {
            moved = false;
            for (int i = 0; i < todo.length; i++) {
                int[] r = all.get(i);
                int na = t.shards().get(r[0]).need();
                int nb = t.shards().get(r[1]).need();
                if (todo[i] == 0 || (r[0] == r[1] ? now[r[0]] < na + nb : now[r[0]] < na || now[r[1]] < nb)) continue;
                now[r[0]] -= na;
                now[r[1]] -= nb;
                now[r[2]] += r[3];
                todo[i]--;
                moved = true;
            }
        }
        return Arrays.stream(todo).sum() == 0 ? sum : Double.POSITIVE_INFINITY;
    }

    /** A tabela inteira, com preços e estoque sorteados: a resposta sai rápido e nunca é pior que comprar pronto. */
    /** Sem comprar, todo shard que dá para alcançar caçando precisa de uma resposta. */
    @Test
    void huntersAlwaysGetAnAnswer() {
        Table t = real();
        int n = t.shards().size();
        boolean[] can = new boolean[n];
        for (int i = 0; i < n; i++) can[i] = t.shards().get(i).hunt();
        for (boolean moved = true; moved; ) {
            moved = false;
            for (int i = 0; i < n; i++) {
                int[] r = t.into()[i];
                for (int k = 0; !can[i] && k < r.length; k += 3) if (can[r[k]] && can[r[k + 1]]) can[i] = moved = true;
            }
        }
        List<String> lost = new java.util.ArrayList<>();
        int reach = 0;
        long at = System.nanoTime();
        for (int i = 0; i < n; i++) {
            if (!can[i] || t.shards().get(i).hunt()) continue;
            reach++;
            if (reach % 4 != 1 && !t.shards().get(i).id().equals("SHARD_GROVE")) continue;
            Purse p = new Purse(new long[n], new long[n], false, purse(t, new long[n], new long[n], new double[n]).rates());
            if (Fusion.solve(t, new Goal(i, 15, false, false), p).best() == null) lost.add(t.shards().get(i).name());
        }
        System.out.println("alcançáveis só por fusão: " + reach + ", sem resposta: " + lost + ", Grove " + can[t.byId().get("SHARD_GROVE")] + ", ms " + (System.nanoTime() - at) / 1_000_000);
        assertEquals(List.of(), lost);
    }

    @Test
    void theWholeGame() {
        Table t = real();
        assertEquals(325, t.shards().size());
        assertEquals(131_748, Arrays.stream(t.into()).mapToInt(r -> r.length / 3).sum());
        assertEquals(2, t.shards().get(t.byId().get("SHARD_GROVE")).need());
        Random dice = new Random(5);
        double[] price = new double[325];
        long[] own = new long[325];
        for (int i = 0; i < 325; i++) {
            price[i] = 500 * Math.exp(dice.nextDouble() * 8);
            own[i] = dice.nextInt(3) == 0 ? dice.nextInt(60) : 0;
        }
        Purse p = purse(t, own, new long[325], price);
        long slowest = 0;
        for (int i = 0; i < 12; i++) {
            int target = 200 + dice.nextInt(120);
            Goal g = new Goal(target, own[target] + 1 + dice.nextInt(48), false, i % 2 == 0);
            long at = System.nanoTime();
            Answer a = Fusion.solve(t, g, p);
            slowest = Math.max(slowest, System.nanoTime() - at);
            assertTrue(a.best().paid() + (g.worth() ? a.best().worth() : 0) <= a.ready().paid() + 1e-3);
            valid(t, g, p, a.best(), "real " + i);
        }
        // Pouco estoque e quase nada com preço: o caso em que o piso não corta nada
        long[] few = new long[325];
        double[] three = new double[325];
        int grove = t.byId().get("SHARD_GROVE");
        int phanpyre = t.byId().get("SHARD_PHANPYRE");
        int bramble = t.byId().get("SHARD_BRAMBLE");
        few[phanpyre] = 7;
        few[bramble] = 4;
        few[t.byId().get("SHARD_MIST")] = 3;
        three[grove] = 45_000;
        three[phanpyre] = 8_000;
        three[bramble] = 20_000;
        long at = System.nanoTime();
        Answer small = Fusion.solve(t, new Goal(grove, 3, false, false), purse(t, few, new long[325], three));
        System.out.println("com pouco estoque: " + (System.nanoTime() - at) / 1_000_000 + " ms");
        assertEquals(24_000, small.best().paid(), 1e-6); // mais 3 Phanpyre e duas fusões
        System.out.println("fusão mais lenta: " + slowest / 1_000_000 + " ms");
        assertTrue(slowest < 8_000_000_000L);
        assertFalse(t.shards().stream().anyMatch(s -> s.name().isEmpty()));
    }
}
