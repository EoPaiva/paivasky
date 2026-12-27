package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.ChestPlan.Offer;
import com.exemplo.paivapack.core.ChestPlan.Pick;
import com.exemplo.paivapack.core.ChestPlan.Plan;
import com.exemplo.paivapack.core.ChestPlan.Run;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class ChestPlanTest {
    private static final long M = 1_000_000;

    private static Run run(String id, long spend, long margin) { return new Run(id, 0, ChestPlan.dungeon(List.of(new Offer(id, spend * M, margin * M, -1)), false, -1)); }

    private static int[] keys(int dungeon) { return new int[] {dungeon, 0, 0, 0, 0, 0}; }

    private static List<String> ids(Plan p) { return p.steps().stream().map(ChestPlan.Step::run).sorted().toList(); }

    @Test
    void theBestChestAloneIsNotTheBestPlan() {
        List<Run> all = List.of(run("A", 30, 20), run("B", 25, 16), run("C", 25, 15));
        Plan fifty = ChestPlan.solve(all, 50 * M, keys(0), 1000);
        assertEquals(List.of("B", "C"), ids(fifty));
        assertEquals(31 * M, fifty.margin());
        assertEquals(50 * M, fifty.spend());
        assertTrue(fifty.exact());
        Plan more = ChestPlan.solve(all, 55 * M, keys(0), 1000);
        assertEquals(List.of("A", "B"), ids(more));
        assertEquals(36 * M, more.margin());
        assertTrue(ChestPlan.solve(all, 0, keys(0), 1000).steps().isEmpty());
    }

    @Test
    void theSecondChestPaysTheKey() {
        List<Offer> two = List.of(new Offer("Bedrock", 0, 5 * M, -1), new Offer("Obsidian", 0, 3 * M, -1));
        Run r = new Run("r", 0, ChestPlan.dungeon(two, false, M));
        Plan with = ChestPlan.solve(List.of(r), 0, keys(1), 1000);
        assertEquals(7 * M, with.margin());
        assertEquals(List.of("Bedrock", "Obsidian"), with.steps().getFirst().pick().chests());
        assertEquals(5 * M, ChestPlan.solve(List.of(r), 0, keys(0), 1000).margin());
        // Um já foi aberto: sobra um, e só com a chave
        Run opened = new Run("r", 0, ChestPlan.dungeon(List.of(two.get(1)), true, M));
        assertEquals(2 * M, ChestPlan.solve(List.of(opened), 0, keys(1), 1000).margin());
        assertTrue(ChestPlan.solve(List.of(opened), 0, keys(0), 1000).steps().isEmpty());
    }

    @Test
    void theOnlyKeyGoesWhereItAddsMore() {
        Run first = new Run("1", 0, ChestPlan.dungeon(List.of(new Offer("a", 0, 10 * M, -1), new Offer("b", 0, 3 * M, -1)), false, M));
        Run second = new Run("2", 0, ChestPlan.dungeon(List.of(new Offer("a", 0, 9 * M, -1), new Offer("b", 0, 7 * M, -1)), false, M));
        Plan p = ChestPlan.solve(List.of(first, second), 0, keys(1), 1000);
        assertEquals((10 + 9 + 6) * M, p.margin());
        assertEquals(2, p.steps().stream().filter(s -> s.run().equals("2")).findFirst().orElseThrow().pick().chests().size());
        // A chave do Kuudra é outra, e a de um tier não abre o outro
        Run hot = new Run("k2", 0, ChestPlan.kuudra(List.of(new Offer("Free", 0, M, -1), new Offer("Paid", 0, 8 * M, 2)), false));
        assertEquals(M, ChestPlan.solve(List.of(hot), 0, new int[] {5, 5, 0, 5, 5, 5}, 1000).margin());
        assertEquals(8 * M, ChestPlan.solve(List.of(hot), 0, new int[] {0, 0, 1, 0, 0, 0}, 1000).margin());
        assertTrue(ChestPlan.kuudra(List.of(new Offer("Free", 0, M, -1)), true).isEmpty());
    }

    @Test
    void aTieSpendsLessThenKeepsKeysThenTakesWhatExpiresFirst() {
        Run late = new Run("a", 900, List.of(new Pick(List.of("x"), 5, 10, keys(0))));
        Run soon = new Run("b", 100, List.of(new Pick(List.of("x"), 5, 10, keys(0))));
        assertEquals(List.of("b"), ids(ChestPlan.solve(List.of(late, soon), 5, keys(0), 1000)));
        Run cheap = new Run("c", 0, List.of(new Pick(List.of("x"), 4, 10, keys(0))));
        assertEquals(List.of("c"), ids(ChestPlan.solve(List.of(late, soon, cheap), 5, keys(0), 1000)));
        Run key = new Run("d", 0, List.of(new Pick(List.of("com"), 4, 10, keys(1)), new Pick(List.of("sem"), 4, 10, keys(0))));
        assertEquals(List.of("sem"), ChestPlan.solve(List.of(key), 5, keys(1), 1000).steps().getFirst().pick().chests());
    }

    private static long brute(List<Run> runs, int at, long budget, int[] stock) {
        if (at == runs.size()) return 0;
        long best = brute(runs, at + 1, budget, stock);
        for (Pick p : runs.get(at).picks()) {
            boolean ok = p.spend() <= budget;
            int[] left = stock.clone();
            for (int k = 0; k < left.length; k++) ok &= (left[k] -= p.keys()[k]) >= 0;
            if (ok) best = Math.max(best, p.margin() + brute(runs, at + 1, budget - p.spend(), left));
        }
        return best;
    }

    private static List<Run> random(Random r, int runs, int chests, long scale) {
        List<Run> all = new ArrayList<>();
        for (int i = 0; i < runs; i++) {
            List<Offer> offers = new ArrayList<>();
            int key = r.nextInt(5) == 0 ? 1 + r.nextInt(2) : -1;
            for (int j = 0; j < chests; j++) offers.add(new Offer("c" + j, r.nextLong(scale), r.nextLong(scale) - scale / 4, key >= 0 && j == 0 ? key : -1));
            all.add(new Run("r" + i, r.nextInt(3) * 1000L, key >= 0 ? ChestPlan.kuudra(offers, false) : ChestPlan.dungeon(offers, r.nextInt(6) == 0, r.nextLong(scale / 4))));
        }
        return all;
    }

    @Test
    void neverWorseThanTryingEverything() {
        Random r = new Random(7);
        for (int n = 0; n < 400; n++) {
            List<Run> all = random(r, 1 + r.nextInt(5), 1 + r.nextInt(3), n % 2 == 0 ? 12 : 50_000_000);
            long budget = r.nextLong(n % 2 == 0 ? 30 : 120_000_000);
            int[] stock = {r.nextInt(3), r.nextInt(2), r.nextInt(2), 0, 0, 0};
            Plan p = ChestPlan.solve(all, budget, stock, 2000);
            assertEquals(brute(all, 0, budget, stock), p.margin(), "caso " + n);
            assertTrue(p.exact() && p.spend() <= budget);
            assertEquals(p.margin(), p.steps().stream().mapToLong(s -> s.pick().margin()).sum());
            List<Run> mixed = new ArrayList<>(all);
            Collections.shuffle(mixed, r);
            assertEquals(ids(p), ids(ChestPlan.solve(mixed, budget, stock, 2000)), "a ordem das páginas não muda o plano");
        }
    }

    @Test
    void sixtyRunsAnswerFast() {
        Random r = new Random(3);
        List<Long> took = new ArrayList<>();
        int exact = 0;
        for (int n = 0; n < 30; n++) {
            List<Run> all = random(r, 60, 6, 40_000_000);
            long began = System.nanoTime();
            Plan p = ChestPlan.solve(all, 300_000_000L + r.nextLong(600_000_000), new int[] {4, 1, 1, 0, 0, 0}, 150);
            took.add((System.nanoTime() - began) / 1_000_000);
            if (p.exact()) exact++;
        }
        Collections.sort(took);
        System.out.println("60 runs: mediana " + took.get(15) + " ms, p95 " + took.get(28) + " ms, exatas " + exact + "/30");
        assertTrue(took.get(28) < 2000, "p95 " + took.get(28));
    }
}
