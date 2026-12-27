package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.FishTrips.Book;
import com.exemplo.paivapack.core.FishTrips.Leg;
import com.exemplo.paivapack.core.FishTrips.Money;
import com.exemplo.paivapack.core.FishTrips.Trip;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FishTripsTest {
    private static final Map<String, Double> PRICE = Map.of("HOOK", 2_000_000.0, "FISH", 1000.0, "WHALE_BAIT", 40_000.0);
    private static final Visits.Rates RATES = new Visits.Rates() {
        @Override
        public double buy(String id, long n) { return PRICE.getOrDefault(id, 0.0) * n; }

        @Override
        public double sell(String id, long n) { return PRICE.getOrDefault(id, 0.0) * n; }
    };

    private static Trip trip(long minutes, long fish) {
        Trip t = new Trip();
        Leg l = new Leg();
        l.time = minutes * 60_000;
        l.items.put("FISH", fish);
        t.legs.add(l);
        return t;
    }

    /** P1 */
    @Test
    void theMarginTakesEveryCostOnce() {
        Trip t = trip(30, 1000);
        t.legs.getFirst().items.put("HOOK", 1L);
        t.legs.getFirst().baits.put("WHALE_BAIT", 10L);
        t.expenses.add(FishTrips.expense("100k gelo"));
        Money m = FishTrips.money(t, RATES);
        assertEquals(2_500_000, m.margin(), 1e-6);
        assertEquals(5_000_000, m.hour(m.margin()), 1e-6);
        assertEquals("HOOK", m.best());
        assertEquals(1_000_000, m.hour(m.without()), 1e-6);
        assertTrue(!m.partial());
        t.legs.getFirst().time = 59_000;
        assertTrue(Double.isNaN(FishTrips.money(t, RATES).hour(1)), "cedo demais");
    }

    /** P2 */
    @Test
    void onlyTheBaitThatWasUsedCosts() {
        Book book = new Book();
        FishTrips f = new FishTrips();
        long now = 0;
        for (int i = 0; i < 10; i++) {
            f.cast(book, now += 10_000);
            if (i >= 2) f.caught(book, now += 5000);
            if (i >= 4) f.baitMoved(book, "WHALE_BAIT", -1, false, now + 100);
        }
        Leg l = FishTrips.open(book).legs.getFirst();
        assertEquals(1, FishTrips.open(book).legs.size());
        assertEquals(10, l.casts);
        assertEquals(8, l.catches);
        assertEquals(6, l.baits.get("WHALE_BAIT"));
        assertEquals(240_000, FishTrips.money(FishTrips.open(book), RATES).baits());
        f.baitMoved(book, "WHALE_BAIT", 20, false, now); // tirou do sack
        f.baitSack(book, "WHALE_BAIT", -23, now + 2000); // vinte foram para a mão, três foram gastas
        assertEquals(9, l.baits.get("WHALE_BAIT"));
        assertNull(l.items.get("WHALE_BAIT"), "tirar do sack não é ganhar isca");
        f.baitMoved(book, "WHALE_BAIT", -5, true, now + 3000);
        f.baitSack(book, "WHALE_BAIT", 5, now + 4000);
        f.baitMoved(book, "WHALE_BAIT", 64, true, now + 5000); // comprou no Bazar
        assertEquals(9, l.baits.get("WHALE_BAIT"), "guardar e comprar não é gastar");
        assertNull(l.items.get("WHALE_BAIT"), "comprar não é pescar isca");
        assertNull(l.items.get("WHALE_BAIT"));
        l.unsure = true;
        assertTrue(FishTrips.money(FishTrips.open(book), RATES).partial(), "sem ver o gasto, o custo fica pendente");
    }

    /** P3 */
    @Test
    void theSameDropCountsOnceAndTwoDropsCountTwice() {
        Book book = new Book();
        FishTrips f = new FishTrips();
        MineLedger ledger = new MineLedger(FishTrips.PAUSE);
        Notebook notes = new Notebook();
        ledger.write(notes);
        ledger.enter("pesca", 0);
        f.cast(book, 0);
        ledger.inventory(Map.of(), false, 0);
        ledger.inventory(Map.of("HOOK", 1), false, 1000);
        ledger.inventory(Map.of(), true, 2000);
        ledger.sack("HOOK", 1, 5000); // foi para o sack: é o mesmo
        ledger.inventory(Map.of(), false, 9000);
        ledger.inventory(Map.of("HOOK", 1), false, 40_000);
        ledger.inventory(Map.of(), true, 41_000); // para uma mochila
        ledger.inventory(Map.of(), false, 45_000);
        ledger.drain(notes, (id, n) -> f.item(book, id, n, 45_000));
        ledger.drain(notes, (id, n) -> f.item(book, id, n, 45_000));
        assertEquals(2, FishTrips.open(book).legs.getFirst().items.get("HOOK"));
    }

    /** P4 */
    @Test
    void theHourUsesTheWholeTime() {
        List<FishTrips.Side> all = FishTrips.compare(List.of(trip(10, 1000), trip(50, 2000)), l -> "", RATES);
        assertEquals(3_000_000, all.getFirst().money().hour(all.getFirst().money().margin()), 1e-6);
    }

    @Test
    void theClockStopsAndEachSetupIsApart() {
        Book book = new Book();
        FishTrips f = new FishTrips();
        f.place("Bayou", false, "ROD_A");
        f.cast(book, 0);
        f.signal(book, 60_000);
        f.signal(book, 1_000_000);
        assertEquals(60_000 + FishTrips.PAUSE, FishTrips.open(book).time());
        f.place("Crimson Isle", true, "ROD_A");
        f.cast(book, 1_010_000);
        assertEquals(2, FishTrips.open(book).legs.size());
        f.pause(book, 1_020_000);
        f.cast(book, 9_000_000);
        assertEquals(60_000 + FishTrips.PAUSE + 20_000, FishTrips.open(book).time(), "o tempo fora não conta");
        assertTrue(f.chat(book, "⛃ GREAT CATCH! You caught 133,431 Coins!", 9_001_000));
        assertEquals(133_431, FishTrips.open(book).legs.getLast().coins);
        f.end(book, 9_002_000);
        assertNull(FishTrips.open(book));
        f.item(book, "HOOK", 1, 9_003_000);
        assertEquals(1, book.trips.size());
        f.cast(book, 9_100_000);
        assertEquals(2, book.trips.size());
        f.item(book, "HOOK", 1, 9_100_000 + FishTrips.PAUSE + 1);
        assertTrue(FishTrips.open(book).legs.getLast().items.isEmpty(), "longe da pesca, o item não veio dela");
    }

    @Test
    void expensesAreWrittenFreely() {
        assertEquals(100_000, FishTrips.expense("100k gelo").coins);
        assertEquals("gelo", FishTrips.expense("100k gelo").name);
        assertEquals("gelo seco", FishTrips.expense("gelo seco 1.5m").name);
        assertEquals(1_500_000, FishTrips.expense("gelo seco 1.5m").coins);
        assertEquals("", FishTrips.expense("250000").name);
        assertNull(FishTrips.expense("gelo"));
    }
}
