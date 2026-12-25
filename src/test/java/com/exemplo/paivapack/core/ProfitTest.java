package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ProfitTest {
    private static double coins(String id) { return Map.of("COBBLESTONE", 1.0, "ENCHANTED_COBBLESTONE", 200.0, "DIAMOND", 8.0, "HYPER_CATALYST", 1000.0).getOrDefault(id, 0.0); }

    private static Minions.Yield day(String kind, int tier, double seconds, String... parts) { return Minions.perDay(new Minions.Setup(kind, tier, List.of(parts), seconds), ProfitTest::coins, ProfitTest::coins); }

    @Test
    void minionTitlesAndTime() {
        assertEquals(new Minions.Setup("Cobblestone", 11, List.of(), 0), Minions.titled("Cobblestone Minion XI"));
        assertNull(Minions.titled("Crafted Minions"));
        assertNull(Minions.titled("Inexistente Minion II"));
        assertNull(Minions.titled("Sand Minion XII"), "o de areia para no XI");
        assertEquals(5.6, Minions.seconds(List.of("", "Time Between Actions: 5.6s", "Max Storage: 960")));
        assertEquals(0, Minions.seconds(List.of("Max Storage: 960")));
    }

    /** Cobblestone XI: 7 s por ação, uma pedra a cada duas ações. */
    @Test
    void minionYield() {
        double stones = 86_400 / 14.0;
        assertEquals(stones, day("Cobblestone", 11, 0).coins(), 0.01);
        assertEquals(stones / 160 * 200, day("Cobblestone", 11, 0, "SUPER_COMPACTOR_3000").coins(), 0.01);
        assertEquals(stones * 1.25, day("Cobblestone", 11, 0, "ENCHANTED_LAVA_BUCKET").coins(), 0.01);
        assertEquals(stones * 1.1 * 8 + stones - stones, day("Diamond", 11, 7, "DIAMOND_SPREADING").coins(), stones, "espalhar soma 10%");
        assertEquals(stones + stones * 0.1 * 8, day("Cobblestone", 11, 0, "DIAMOND_SPREADING").coins(), 0.01);
        assertEquals(86_400 / 10.0, day("Cobblestone", 11, 5).coins(), 0.01, "o tempo do menu já traz os bônus");
        Minions.Yield fast = day("Cobblestone", 11, 0, "HYPER_CATALYST");
        assertEquals(stones * 4, fast.coins(), 0.01);
        assertEquals(4000, fast.fuel(), 0.01, "quatro por dia");
        assertEquals(15 * 64 / stones, day("Cobblestone", 11, 0).full(), 0.001);
        assertNull(day("Nada", 1, 0));
    }

    @Test
    void menuTimeWithoutBonusesStillGetsThem() {
        assertEquals(day("Cobblestone", 11, 0, "ENCHANTED_LAVA_BUCKET").coins(), day("Cobblestone", 11, 7, "ENCHANTED_LAVA_BUCKET").coins(), 0.01);
        assertEquals(86_400 / 11.2, day("Cobblestone", 11, 5.6, "ENCHANTED_LAVA_BUCKET").coins(), 0.01);
    }

    @Test
    void islandAddsUpAndIsKept() {
        MinionBook book = new MinionBook();
        Minions.Setup one = new Minions.Setup("Cobblestone", 11, List.of("SUPER_COMPACTOR_3000", "DIAMOND_SPREADING"), 5.6);
        MinionBook.Place at = new MinionBook.Place(1, 70, -3);
        assertTrue(book.put(at, new MinionBook.Seen(one, 500, 1000)));
        assertFalse(book.put(at, new MinionBook.Seen(one, 500, 2000)), "só a hora mudou");
        assertTrue(book.put(at, new MinionBook.Seen(one, 0, 3000)), "coletou");
        book.put(new MinionBook.Place(2, 70, -3), new MinionBook.Seen(new Minions.Setup("Cobblestone", 11, List.of(), 7), 100, 3000));
        MinionBook again = MinionBook.fromText(book.toText() + "linha ruim\n");
        assertEquals(book.all(), again.all());
        assertTrue(again.remove(at));
        MinionBook.Total hour = again.total(ProfitTest::coins, ProfitTest::coins, 3000 + 3_600_000);
        assertEquals(1, hour.count());
        assertEquals(100 + 3600 / 14.0, hour.stored(), 0.01, "uma hora de pedras a mais");
        assertEquals(15 * 64, again.total(ProfitTest::coins, ProfitTest::coins, 3000 + 86_400_000L * 30).stored(), 0.01, "não passa do que cabe");
    }

    @Test
    void forgeKeepsOnlyWhatPays() {
        String one = "{\"craftData\":{\"itemId\":\"%s\",\"itemName\":\"§6Skeleton Key\",\"sellPrice\":%s,\"craftCost\":100,\"ingredients\":[{\"itemId\":\"PERFECT_PLATE\",\"count\":2,\"cost\":90}],\"volume\":%s,\"median\":%s},\"duration\":1800,\"requiredHotMLevel\":10}";
        String json = "[" + String.join(",", one.formatted("A", 300, 50, 200), one.formatted("B", 400, 50, 0), one.formatted("PARADO", 900, 0.2, 900), one.formatted("PREJUIZO", 90, 50, 90)) + "]";
        List<ForgeFlips.Flip> all = ForgeFlips.read(json, id -> id.equals("B"));
        assertEquals(List.of("B", "A"), all.stream().map(ForgeFlips.Flip::id).toList());
        assertEquals("Skeleton Key", all.getFirst().name());
        assertEquals(200 * 0.98 - 100, all.getLast().profit(), 0.001, "vale a mediana, e não o pedido de um só");
        assertEquals(2 * (200 * 0.98 - 100), all.getLast().hourly(), 0.001, "meia hora cada, e o mercado compra 50 por dia");
        assertEquals(96 * 12 / 24.0, new ForgeFlips.Flip("X", "X", 196, 100, 30, 0, 12, Map.of()).hourly(), 0.001, "30 segundos cada, mas só 12 vendas por dia");
        assertEquals(new ForgeFlips.Part(2, 90), all.getLast().parts().get("PERFECT_PLATE"));
        assertEquals(10, all.getLast().hotm());
    }

    @Test
    void bits() {
        assertTrue(BitsShop.is("Bits Shop - Kat Items") && BitsShop.is("Community Shop"));
        assertEquals(1350, BitsShop.cost(List.of("", "Cost", "1,350 Bits", "", "Click to trade!")));
        assertEquals(500, BitsShop.cost(List.of("Cost: 500 Bits")));
        assertEquals(0, BitsShop.cost(List.of("Bits Purse: 1,000 Bits")));
        Map<String, Double> sell = Map.of("KAT_FLOWER", 1_000_000.0, "HEAT_CORE", 3_000_000.0);
        List<BitsShop.Offer> best = BitsShop.best(id -> sell.getOrDefault(id, 0.0));
        assertEquals(List.of("KAT_FLOWER", "HEAT_CORE"), best.stream().map(BitsShop.Offer::id).toList());
        assertEquals(2000, best.getFirst().each());
    }

    @Test void theNextTierIsFasterAndKeepsWhatIsInIt() {
        Minions.Setup now = new Minions.Setup("Cobblestone", 5, java.util.List.of("COMPACTOR"), 0);
        Minions.Setup up = Minions.up(now);
        assertEquals(6, up.tier());
        assertEquals(now.parts(), up.parts());
        assertTrue(Minions.perDay(up, id -> 1, id -> 0).coins() >= Minions.perDay(now, id -> 1, id -> 0).coins());
        assertNull(Minions.up(new Minions.Setup("Cobblestone", 12, java.util.List.of(), 0)));
        assertNull(Minions.up(new Minions.Setup("Nada", 5, java.util.List.of(), 0)));
    }

    @Test void theMaterialsLeaveTheMinionOut() {
        var ways = Recipes.read(java.util.List.of("COBBLESTONE_GENERATOR_6\tC1\tENCHANTED_COBBLESTONE*16,COBBLESTONE_GENERATOR_5*1")).get("COBBLESTONE_GENERATOR_6");
        assertEquals(java.util.List.of(new Recipes.Part("ENCHANTED_COBBLESTONE", 16)), Minions.materials(ways));
        assertTrue(Minions.materials(java.util.List.of()).isEmpty());
    }
}
