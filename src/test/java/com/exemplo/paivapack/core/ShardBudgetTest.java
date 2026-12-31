package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.ShardBudget.Cart;
import com.exemplo.paivapack.core.ShardBudget.Choice;
import com.exemplo.paivapack.core.ShardEffects.Effect;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.ToLongFunction;
import org.junit.jupiter.api.Test;

class ShardBudgetTest {
    private static final long M = 1_000_000;
    private static final Choice A = new Choice("A", 0, 1, 1, 9, 6 * M), B = new Choice("B", 0, 1, 1, 7, 5 * M), C = new Choice("C", 0, 1, 1, 7, 5 * M);
    private static final List<List<Choice>> ABC = List.of(List.of(A), List.of(B), List.of(C));
    private static final ToLongFunction<List<Choice>> SUM = l -> l.stream().mapToLong(Choice::cost).sum();

    /** O exemplo da especificação: a melhor razão sozinha não é a melhor compra. */
    @Test
    void theWholeCartWins() {
        Cart best = ShardBudget.best(ABC, 10 * M, SUM, true);
        assertEquals(List.of(B, C), best.picks());
        assertEquals(14, best.gain());
        assertEquals(10 * M, best.spent());
        assertTrue(best.proven());
        assertEquals(List.of(A), ShardBudget.best(ABC, 6 * M, SUM, true).picks());
        assertEquals(List.of(), ShardBudget.best(ABC, 4 * M, SUM, true).picks());
    }

    @Test
    void theSameShardIsNotSpentTwice() {
        // B e C usam o mesmo ingrediente guardado: juntas, é preciso repor
        ToLongFunction<List<Choice>> shared = l -> SUM.applyAsLong(l) + (l.contains(B) && l.contains(C) ? M : 0);
        Cart best = ShardBudget.best(ABC, 10 * M, shared, false);
        assertEquals(List.of(A), best.picks());
        assertEquals(9, best.gain());
        assertFalse(best.proven());
        assertEquals(List.of(B, C), ShardBudget.best(ABC, 11 * M, l -> l.contains(A) ? -1 : shared.applyAsLong(l), false).picks());
    }

    /** Contra todas as combinações possíveis, em casos sorteados. */
    @Test
    void matchesTryingEverything() {
        Random dice = new Random(7);
        for (int round = 0; round < 300; round++) {
            List<List<Choice>> groups = new ArrayList<>();
            for (int g = 0; g < 4; g++) {
                List<Choice> group = new ArrayList<>();
                long cost = 0;
                for (int i = 1; i <= 3; i++) group.add(new Choice("" + g, 0, i, i, i * (g + 1) * 0.5, cost += dice.nextInt(20)));
                if (dice.nextInt(4) == 0) group.set(2, new Choice("" + g, 0, 3, 3, 9, -1));
                groups.add(group);
            }
            long budget = dice.nextInt(60);
            Cart best = ShardBudget.best(groups, budget, SUM, true);
            assertTrue(best.spent() <= budget);
            assertEquals(everything(groups, 0, budget), best.gain(), 1e-6);
            assertEquals(best.picks().size(), best.picks().stream().map(Choice::id).distinct().count(), "um nível só por atributo");
        }
    }

    private static double everything(List<List<Choice>> groups, int at, long left) {
        if (at == groups.size()) return 0;
        double best = everything(groups, at + 1, left);
        for (Choice c : groups.get(at)) if (c.possible() && c.cost() <= left) best = Math.max(best, c.gain() + everything(groups, at + 1, left - c.cost()));
        return best;
    }

    @Test
    void readsTheBudget() {
        assertEquals(500_000, ShardBudget.read("500k"));
        assertEquals(10 * M, ShardBudget.read("10m"));
        assertEquals(1_500_000, ShardBudget.read("1,5m"));
        assertEquals(1_500_000, ShardBudget.read("1.5M coins"));
        assertEquals(1000 * M, ShardBudget.read("1b"));
        assertEquals(1_500_000, ShardBudget.read("1.500.000"));
        assertEquals(0, ShardBudget.read("0"));
        for (String no : new String[] {"", "-5m", "1.500m", "1,5", "10mm", "9999999b", "dez", "1.5.0", "1e9"}) assertEquals(-1, ShardBudget.read(no), no);
    }

    @Test
    void effectsComeFromTheText() {
        assertEquals(325, ShardEffects.texts().size());
        assertEquals(List.of(new Effect("Sweep", 5, false, "towards Fig Trees", true)), ShardEffects.of("SHARD_CROW"));
        assertEquals(List.of(new Effect("Fig Fortune", 10, false, "", true), new Effect("Mangrove Fortune", 10, false, "", true)), ShardEffects.of("SHARD_PHANFLARE"));
        assertEquals(List.of("Mining Fortune", "Farming Fortune", "Foraging Fortune"), ShardEffects.parse("Grants +1 Mining Fortune, Farming Fortune, and Foraging Fortune.").stream().map(Effect::stat).toList());
        assertEquals(List.of("while in the Mines of Divan", "while in the Mines of Divan"),
                ShardEffects.parse("Grants +5 Mining Speed and +2.5 Ore Fortune while in the Mines of Divan.").stream().map(Effect::when).toList());
        assertFalse(ShardEffects.parse("Grants +1 Fig Fortune for every digit in your Fig Log collection. (Max 10M collection)").getFirst().sure());
        assertTrue(ShardEffects.parse("Your Wisdom Attributes are +2% stronger.").isEmpty(), "o que não é um número simples fica de fora");
        assertEquals(5, ShardEffects.measured("SHARD_CROW", 4, "Grants +20 ∮ Sweep towards Fig Trees."), 1e-9);
        assertEquals(-1, ShardEffects.measured("SHARD_CROW", 4, "Grants +20 Health."));
    }

    @Test
    void everyGoalHasSomethingToBuy() {
        for (ShardGoals.Goal g : ShardGoals.all()) {
            assertTrue(ShardEffects.texts().keySet().stream().anyMatch(id -> ShardEffects.of(id).stream().anyMatch(e -> g.counts(e, false) > 0)), g.id());
            for (String when : g.sometimes()) assertTrue(ShardEffects.texts().keySet().stream().anyMatch(id -> ShardEffects.of(id).stream().anyMatch(e -> g.stats().contains(e.stat()) && e.when().equals(when))), g.id() + ": " + when);
        }
        ShardGoals.Goal fig = ShardGoals.named("sweepFig");
        assertEquals(5, fig.counts(ShardEffects.of("SHARD_CROW").getFirst(), false));
        Effect night = ShardEffects.of("SHARD_PHANPYRE").getFirst();
        assertEquals(0, fig.counts(night, false));
        assertEquals(1, fig.counts(night, true));
        assertTrue(fig.depends(night, false));
        assertEquals(ShardGoals.all().size(), ShardGoals.all().stream().map(ShardGoals.Goal::id).distinct().count());
    }

    @Test
    void theEdgesOfTheBudget() {
        assertEquals(1000_000 * M, ShardBudget.read("1000b"), "o maior aceito");
        assertEquals(1000_000 * M, ShardBudget.read("1000000000000"));
        assertEquals(-1, ShardBudget.read("1000000000001"));
        Choice free = new Choice("F", 0, 1, 0, 2, 0), useless = new Choice("U", 0, 1, 1, 0, 0), dear = new Choice("D", 0, 1, 1, 50, 11 * M), never = new Choice("N", 0, 1, 1, 90, -1);
        Cart gift = ShardBudget.best(List.of(List.of(free), List.of(useless), List.of(dear), List.of(never)), 0, SUM, true);
        assertEquals(List.of(free), gift.picks(), "o que já dá para fazer sem gastar entra, o que não rende não");
        assertEquals(0, gift.spent());
        assertTrue(gift.proven());
        // O mesmo ganho: vale a mais barata e, no mesmo preço, a de menos passos
        Choice cheap = new Choice("X", 0, 1, 1, 9, 5 * M);
        assertEquals(List.of(cheap), ShardBudget.best(List.of(List.of(A), List.of(cheap)), 8 * M, SUM, true).picks());
        Choice half = new Choice("H", 0, 1, 1, 4.5, 3 * M), other = new Choice("I", 0, 1, 1, 4.5, 3 * M);
        assertEquals(List.of(A), ShardBudget.best(List.of(List.of(half), List.of(other), List.of(A)), 6 * M, SUM, true).picks());
        // Nenhum par cabe junto, nem com as trocas: sobra a melhor sozinha, sem dizer que é a melhor de todas
        List<List<Choice>> many = new ArrayList<>();
        for (int i = 0; i < 12; i++) many.add(List.of(new Choice("m" + i, 0, 1, 1, 1 + i, M), new Choice("m" + i, 0, 2, 2, 40, 99 * M)));
        Cart alone = ShardBudget.best(many, 12 * M, l -> -1, false);
        assertEquals("m11", alone.picks().getFirst().id());
        assertEquals(1, alone.picks().size());
        assertTrue(alone.spent() == M && alone.gain() == 12 && !alone.proven());
        assertEquals(Double.POSITIVE_INFINITY, ShardBudget.each(useless));
        assertEquals(1_000_000, ShardBudget.each(new Choice("E", 0, 1, 1, 6, 6 * M)));
    }

    /** Combinações demais para guardar todas: a resposta continua dentro do orçamento e boa, e não diz que é a melhor. */
    @Test
    void tooManyToProve() {
        List<List<Choice>> groups = new ArrayList<>();
        for (int i = 0; i < 17; i++) groups.add(List.of(new Choice("g" + i, 0, 1, 1, 1L << i, 1L << i)));
        Cart best = ShardBudget.best(groups, (1L << 17) - 1, SUM, true);
        assertFalse(best.proven());
        assertTrue(best.spent() <= (1L << 17) - 1);
        assertEquals((1 << 17) - 1, best.gain(), "a maior de todas nunca é cortada");
        Cart part = ShardBudget.best(groups, 100_000, SUM, true);
        assertTrue(part.spent() <= 100_000 && part.gain() > 99_900, "" + part.gain());
    }

    @Test
    void whatEachGoalCounts() {
        ShardGoals.Goal fig = ShardGoals.named("sweepFig");
        assertEquals(0, fig.counts(new Effect("Sweep", 5, true, "", true), true), "uma porcentagem não soma com pontos");
        assertEquals(0, fig.counts(new Effect("Sweep", 5, false, "", false), true));
        assertEquals(0, fig.counts(new Effect("Health", 5, false, "", true), true));
        assertEquals(5, fig.counts(new Effect("Sweep", 5, false, "", true), false));
        assertEquals(0, fig.counts(new Effect("Sweep", 5, false, "towards Helix Trees", true), true));
        assertTrue(fig.depends(new Effect("Sweep", 5, false, "", false), true), "sem certeza, é dito sempre");
        assertFalse(fig.depends(new Effect("Sweep", 5, false, "during the night", true), true), "já entrou na conta");
        assertFalse(fig.depends(new Effect("Sweep", 5, false, "", true), false));
        assertFalse(fig.depends(new Effect("Health", 5, false, "during the night", false), false));
        assertEquals("during the night", fig.note(new Effect("Sweep", 5, false, "during the night", true)));
        assertEquals("", fig.note(new Effect("Sweep", 5, false, "towards Fig Trees", true)));
        java.util.function.Function<ShardGoals.Area, List<String>> ids = a -> ShardGoals.of(a).stream().map(ShardGoals.Goal::id).toList();
        assertEquals(List.of("fig", "mangrove", "helix", "sweepFig", "sweepMangrove", "sweepHelix", "woodXp"), ids.apply(ShardGoals.Area.FORAGING));
        assertEquals(List.of("ore", "block", "gem", "mineSpeed", "mineXp"), ids.apply(ShardGoals.Area.MINING));
        assertEquals(List.of("crop", "bloom", "pest", "cropXp"), ids.apply(ShardGoals.Area.FARMING));
        assertEquals(List.of("fishSpeed", "creature", "double", "treasure", "trophy", "fishXp"), ids.apply(ShardGoals.Area.FISHING));
        assertEquals(List.of("hunt", "track", "huntXp"), ids.apply(ShardGoals.Area.HUNTING));
    }
}
