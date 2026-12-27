package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.ChestMemory.Cost;
import com.exemplo.paivapack.core.ChestMemory.Head;
import com.exemplo.paivapack.core.ChestMemory.Run;
import com.exemplo.paivapack.core.ChestMemory.Seen;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ChestMemoryTest {
    private static final long NOW = 1_800_000_000_000L;
    private static final long HOUR = 3_600_000;
    private static final Prices PRICES = Prices.parse("{\"products\":{\"ESSENCE_WITHER\":{\"quick_status\":{\"sellPrice\":4000,\"buyPrice\":4100}},"
            + "\"DUNGEON_CHEST_KEY\":{\"quick_status\":{\"sellPrice\":900000,\"buyPrice\":1000000}}}}", "{\"SPIRIT_DECOY\":7000000}");
    @TempDir Path dir;

    private static Head head(String ago, String ana, String state) {
        return ChestMemory.head("Master Mode Catacombs - Floor VII", List.of("Players:", ana + ": Mage (41)", "Bia: Tank (50)", "", "Score: 302 (S+)", "Completed: " + ago + " ago", "", state), NOW);
    }

    private static Head head(String ago, String ana) { return head(ago, ana, "No chests opened yet!"); }

    private static Seen chest(String name, String... lore) { return ChestMemory.seen(name, List.of(lore), "M7", l -> "", PRICES); }

    @Test
    void readsWhoPlayedAndThePage() {
        Head h = head("4 minutes", "Ana");
        assertEquals(List.of("Ana", "Bia"), h.players());
        assertEquals("M7", h.run().floor());
        assertFalse(h.done());
        assertTrue(head("4 minutes", "Ana", "No more chests to open!").done());
        assertArrayEquals(new int[] {2, 3}, ChestMemory.page("(2/3) Croesus"));
        assertArrayEquals(new int[] {1, 1}, ChestMemory.page("Croesus"));
    }

    @Test
    void theSameRunIsNotCountedAgainWhenThePageMoves() {
        ChestMemory all = new ChestMemory();
        List<Run> first = meet(all, NOW, List.of(head("2 hours", "Ana"), head("5 hours", "Caio")));
        all.learn(first.get(0), List.of(chest("Wood Chest", "Contents", "Spirit Stone", "", "Cost", "FREE")), true);
        List<Run> again = meet(all, NOW + 1000, List.of(head("5 hours", "Caio"), head("2 hours", "Ana")));
        assertSame(first.get(0), again.get(1));
        assertSame(first.get(1), again.get(0));
        assertEquals(2, all.runs().size());
        assertEquals(1, again.get(1).chests.size());
    }

    private static List<Run> meet(ChestMemory all, long now, List<Head> page) { return all.meet(page, List.of(), true, now); }

    @Test
    void equalRunsKeepTheirPlaceInTheOrder() {
        ChestMemory all = new ChestMemory();
        List<Run> three = meet(all, NOW, List.of(head("2 hours", "Ana"), head("2 hours", "Ana"), head("2 hours", "Ana")));
        assertEquals(3, all.runs().size());
        // Uma nova entra na frente, e as três descem
        List<Run> four = meet(all, NOW + 600_000, List.of(head("9 minutes", "Ana"), head("2 hours", "Ana"), head("2 hours", "Ana"), head("2 hours", "Ana")));
        assertEquals(three, four.subList(1, 4));
        // Só uma parte delas, sem ter visto a página de antes: não dá para saber quais são
        List<Run> page = all.meet(List.of(head("2 hours", "Ana"), head("2 hours", "Ana")), List.of(), false, NOW);
        assertNull(page.get(0));
        assertNull(page.get(1));
        assertEquals(4, all.runs().size(), "na dúvida, não cria outra");
        // Vista a página de antes, dá
        assertEquals(four.subList(2, 4), all.meet(List.of(head("2 hours", "Ana"), head("2 hours", "Ana")), four.subList(0, 2), true, NOW));
    }

    @Test
    void anOutOfOrderListOnlyKeepsWhatIsUnique() {
        ChestMemory all = new ChestMemory();
        List<Run> runs = meet(all, NOW, List.of(head("2 hours", "Ana"), head("2 hours", "Ana"), head("5 hours", "Caio")));
        List<Run> mixed = meet(all, NOW, List.of(head("5 hours", "Caio"), head("2 hours", "Ana"), head("2 hours", "Ana")));
        assertSame(runs.get(2), mixed.get(0));
        assertNull(mixed.get(1));
        assertNull(mixed.get(2));
    }

    @Test
    void aClosedChestNeverBecomesAnotherRun() {
        ChestMemory all = new ChestMemory();
        List<Run> two = meet(all, NOW, List.of(head("2 hours", "Ana"), head("2 hours", "Ana")));
        all.bought(two.get(1), "Wood Chest", false);
        List<Run> page = all.meet(List.of(head("2 hours", "Ana", "Opened Chest: Wood")), List.of(two.get(0)), true, NOW);
        assertSame(two.get(1), page.getFirst());
        meet(all, NOW, List.of(head("2 hours", "Ana"), head("2 hours", "Ana", "No more chests to open!")));
        assertTrue(two.get(1).done);
        assertFalse(two.get(0).done);
    }

    @Test
    void eachStateOfAChestIsDifferent() {
        Seen free = chest("Wood Chest", "Contents", "Spirit Stone", "", "Cost", "FREE");
        assertEquals(Cost.FREE, free.cost);
        Seen paid = chest("Bedrock Chest", "Contents", "Spirit Stone", "Wither Essence x50", "", "Cost", "2,000,000 Coins");
        assertEquals(Cost.COINS, paid.cost);
        assertEquals(2_000_000, paid.coins);
        Seen odd = chest("Gold Chest", "Contents", "Spirit Stone", "", "Cost", "??? Coins");
        assertEquals(Cost.UNREAD, odd.cost);
        assertEquals(Cost.UNREAD, chest("Gold Chest", "Contents", "Spirit Stone").cost, "sem a linha do preço não é de graça");
        Seen priceless = chest("Emerald Chest", "Contents", "Coisa Nova", "", "Cost", "500,000 Coins");
        Run r = new Run();
        r.floor = "M7";
        r.chests = List.of(free, paid, odd, priceless);
        ChestMemory.Value v = ChestMemory.value(r, PRICES, PRICES, true);
        assertEquals(List.of("Wood Chest", "Bedrock Chest"), v.offers().stream().map(ChestPlan.Offer::chest).toList());
        assertEquals(7_000_000, v.offers().get(0).margin());
        assertEquals(7_000_000 + 200_000 - 2_000_000, v.offers().get(1).margin());
        assertEquals(List.of("Gold Chest"), v.unread());
        assertEquals(List.of("Emerald Chest"), v.missing());
        assertEquals(5_000_000, ChestMemory.value(r, PRICES, PRICES, false).offers().get(1).margin(), "sem contar as essências");
        // Bolsa vazia, ou que não se leu: só o de graça
        ChestPlan.Plan p = ChestPlan.solve(List.of(new ChestPlan.Run("r", 0, ChestMemory.picks(r, v, PRICES, true))), 0, new int[ChestPlan.KEYS], 100);
        assertEquals(List.of("Wood Chest"), p.steps().getFirst().pick().chests());
    }

    @Test
    void afterTheFirstChestOnlyTheKeyOpensMore() {
        ChestMemory all = new ChestMemory();
        Run r = meet(all, NOW, List.of(head("2 hours", "Ana"))).getFirst();
        all.learn(r, List.of(chest("Wood Chest", "Contents", "Spirit Stone", "", "Cost", "FREE"), chest("Obsidian Chest", "Contents", "Spirit Stone", "", "Cost", "1,000,000 Coins")), true);
        all.bought(r, "Wood Chest", false);
        List<ChestPlan.Pick> left = ChestMemory.picks(r, ChestMemory.value(r, PRICES, PRICES, true), PRICES, true);
        assertEquals(1, left.size());
        assertEquals(5_000_000, left.getFirst().margin());
        assertEquals(1, left.getFirst().keys()[ChestPlan.DUNGEON_KEY]);
        all.bought(r, "Obsidian Chest", false);
        assertTrue(r.done && r.chests.isEmpty(), "depois do segundo não há terceiro");
    }

    @Test
    void aRerollReplacesWhatWasThere() {
        ChestMemory all = new ChestMemory();
        Run r = meet(all, NOW, List.of(head("2 hours", "Ana"))).getFirst();
        all.learn(r, List.of(chest("Wood Chest", "Contents", "Spirit Stone", "", "Cost", "FREE")), true);
        all.learn(r, List.of(chest("Wood Chest", "Contents", "Wither Essence x5", "", "Cost", "FREE")), true);
        assertEquals(1, r.chests.size());
        assertEquals("Wither Essence x5", r.chests.getFirst().parts.getFirst().name());
    }

    @Test
    void whatWasSeenAtTheEndOfTheRunIsFoundInTheMenu() {
        ChestMemory all = new ChestMemory();
        Run end = all.finished("M7", NOW - 2 * HOUR - 60_000);
        all.learn(end, List.of(chest("Bedrock Chest", "Contents", "Spirit Stone", "", "Cost", "1,000,000 Coins")), false);
        assertSame(end, meet(all, NOW, List.of(head("2 hours", "Ana"))).getFirst());
        assertFalse(end.whole, "falta ver os outros baús dela");
        assertNotSame(end, meet(all, NOW, List.of(head("30 hours", "Ana"))).getFirst());
    }

    @Test
    void goneAndExpiredRunsLeaveAndTheRestSurvivesARestart() throws IOException {
        ChestMemory all = new ChestMemory();
        List<Run> two = meet(all, NOW, List.of(head("2 hours", "Ana"), head("70 hours", "Caio")));
        assertTrue(all.changed());
        Path file = dir.resolve("p.json");
        all.save(file);
        assertFalse(all.changed());
        assertEquals(1, ChestMemory.load(file, NOW + 5 * HOUR).runs().size());
        all.only(List.of(two.get(1)), true);
        assertEquals(2, all.runs().size(), "a lista do Kuudra é outra");
        all.only(List.of(two.get(1)), false);
        assertEquals(List.of(two.get(1)), all.runs());
    }
}
