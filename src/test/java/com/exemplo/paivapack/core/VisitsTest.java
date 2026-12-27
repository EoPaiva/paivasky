package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.Visits.Cost;
import com.exemplo.paivapack.core.Visits.Offer;
import com.exemplo.paivapack.core.Visits.Rates;
import com.exemplo.paivapack.core.Visits.State;
import com.exemplo.paivapack.core.Visits.Visit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class VisitsTest {
    private static List<String> lore(String coin) {
        return List.of("Items Required:", " Enchanted Hay Bale x28", " Compost", "", "Rewards:", " +7.2k Farming XP", " +15 Garden Experience", " " + coin, " +10 Bits", " Jacob's Ticket", "", "Click to give!");
    }

    private static Rates at(double each) {
        return new Rates() {
            public double buy(String id, long n) { return each * n; }

            public double sell(String id, long n) { return each * n; }
        };
    }

    private static Offer offer(String name, long coin, Map<String, Integer> needs) { return new Offer(name, needs, coin, "Brass", 0, 0, 0, List.of(), false); }

    @Test
    void theOfferIsReadWhole() {
        Offer o = Visits.read("Jacob", lore("+23 Brass"));
        assertEquals(Map.of("Enchanted Hay Bale", 28, "Compost", 1), o.needs());
        assertEquals(23, o.coin());
        assertEquals("Brass", o.label());
        assertEquals(7200, o.farming());
        assertEquals(15, o.garden());
        assertEquals(10, o.bits());
        assertEquals(List.of("Jacob's Ticket"), o.gifts());
        assertFalse(o.odd());
        assertEquals(150, Visits.read("Jacob", lore("+150 Brass ❤")).coin());
        assertEquals("Copper", Visits.read("Jacob", lore("+23 Copper")).label());
    }

    @Test
    void aCopperIngotIsNotTheGardenCoin() {
        Offer o = Visits.read("Jacob", lore("+3 Copper Ingot"));
        assertEquals(0, o.coin());
        assertTrue(o.gifts().contains("3 Copper Ingot"));
    }

    /** V1 */
    @Test
    void whatIsAlreadyYoursStillCosts() {
        for (String label : List.of("Brass", "Copper")) {
            Offer o = new Offer("Ana", Map.of("X", 30), 60, label, 0, 0, 0, List.of(), false);
            Cost c = Visits.cost(o, x -> x, id -> 20, at(10_000));
            assertEquals(100_000, c.paid());
            assertEquals(200_000, c.value());
            assertEquals(5_000, c.each(o.coin()));
            assertEquals(1_666.67, c.paidEach(o.coin()), 0.01);
        }
    }

    /** V2 */
    @Test
    void oneStockServesTheWholeQueue() {
        List<Cost> plan = Visits.plan(List.of(offer("A", 10, Map.of("X", 6)), offer("B", 10, Map.of("X", 6))), x -> x, id -> 8, at(100));
        assertEquals(4, plan.stream().flatMap(c -> c.parts().stream()).mapToLong(Visits.Part::left).sum());
        assertEquals(6, plan.get(0).parts().getFirst().own());
        assertEquals(2, plan.get(1).parts().getFirst().own());
        assertEquals(400, plan.get(0).paid() + plan.get(1).paid());
    }

    @Test
    void theLotPriceIsSharedAndNeverMultipliedAgain() {
        Rates steep = new Rates() { // o livro sobe: 5 custam 500 e 10 custam 2.000
            public double buy(String id, long n) { return n <= 5 ? n * 100 : 500 + (n - 5) * 300; }

            public double sell(String id, long n) { return 0; }
        };
        List<Cost> plan = Visits.plan(List.of(offer("A", 1, Map.of("X", 5)), offer("B", 1, Map.of("X", 5))), x -> x, id -> 0, steep);
        assertEquals(2_000, plan.get(0).paid() + plan.get(1).paid(), 1e-6);
        assertEquals(500, Visits.cost(offer("A", 1, Map.of("X", 5)), x -> x, id -> 0, steep).paid());
    }

    @Test
    void noPriceIsNotFree() {
        Cost c = Visits.cost(offer("A", 10, Map.of("X", 5)), x -> x, id -> 0, at(0));
        assertTrue(c.partial());
        assertTrue(Double.isNaN(c.each(10)));
        assertTrue(Double.isNaN(Visits.cost(offer("A", 0, Map.of("X", 5)), x -> x, id -> 0, at(5)).each(0)), "sem moeda não há razão");
    }

    /** V3 */
    @Test
    void theAverageWeighsWhatWasReceived() {
        List<Visit> book = new ArrayList<>();
        Visits.close(book, "Ana", "RARE", State.ACCEPTED, offer("Ana", 60, Map.of("X", 30)), new Cost(List.of(), 300_000, 0, false), 1);
        Visits.close(book, "Bia", "RARE", State.ACCEPTED, offer("Bia", 10, Map.of("X", 10)), new Cost(List.of(), 100_000, 0, false), 2);
        Visits.Sum s = Visits.sum(book, v -> true);
        assertEquals(5_714.29, s.each(), 0.01);
        assertEquals(7_500, s.median());
        assertEquals(5_000, Visits.sum(book, v -> v.name.equals("Ana")).each());
    }

    /** V4 */
    @Test
    void onlyTheGamesWordIsADelivery() {
        List<Visit> book = new ArrayList<>();
        Offer ana = offer("Ana", 60, Map.of("X", 30));
        Cost cost = new Cost(List.of(), 300_000, 0, false);
        assertNull(Visits.accepted("Ana: OFFER ACCEPTED? Not yet"));
        assertNull(Visits.accepted("[MVP+] Ana: OFFER ACCEPTED with Jacob (RARE)"));
        assertEquals("Jacob", Visits.accepted("  OFFER ACCEPTED with Jacob (UNCOMMON)")[0]);
        assertEquals("UNCOMMON", Visits.accepted("  OFFER ACCEPTED with Jacob (UNCOMMON)")[1]);
        assertNotNull(Visits.close(book, "Ana", "RARE", State.ACCEPTED, ana, cost, 1_000));
        assertNull(Visits.close(book, "Ana", "RARE", State.ACCEPTED, null, null, 1_200), "a mesma confirmação");
        Visits.close(book, "Bia", "RARE", State.REFUSED, offer("Bia", 60, Map.of()), cost, 2_000);
        assertEquals(1, Visits.sum(book, v -> true).visits(), "a recusada não é uma entrega");
        assertNotNull(Visits.close(book, "Ana", "RARE", State.ACCEPTED, ana, cost, 5_000), "outra visita da mesma pessoa");
        assertEquals(2, Visits.sum(book, v -> true).visits());
        assertEquals(120, Visits.sum(book, v -> true).coin());
    }

    @Test
    void aVisitNobodySawIsKeptWithoutANumber() {
        List<Visit> book = new ArrayList<>();
        Visits.close(book, "Ana", "RARE", State.ACCEPTED, null, null, 1);
        Visits.Sum s = Visits.sum(book, v -> true);
        assertEquals(1, s.visits());
        assertTrue(Double.isNaN(s.each()));
    }

    /** I2 */
    @Test
    void visitorsAndTheMachineDoNotShareTheSameUnits() {
        assertEquals(4, 8 - Visits.free(10, 6));
        assertEquals(0, Math.max(0, 8 - Visits.free(10, 0)));
    }

    @Test
    void aSecondVisitWithoutTheOfferStillCounts() {
        List<Visit> book = new ArrayList<>();
        assertNotNull(Visits.close(book, "Ana", "RARE", State.ACCEPTED, null, null, 1_000));
        assertNull(Visits.close(book, "Ana", "RARE", State.ACCEPTED, null, null, 5_000));
        assertNotNull(Visits.close(book, "Ana", "RARE", State.ACCEPTED, null, null, 900_000));
    }

    @Test
    void aPartialCostHasNoPricePerCoin() {
        assertTrue(Double.isNaN(new Cost(List.of(), 100, 0, true).each(10)));
        assertEquals(10, new Cost(List.of(), 100, 0, false).each(10));
    }
}
