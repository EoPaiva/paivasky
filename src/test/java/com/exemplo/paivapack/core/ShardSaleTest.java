package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.ShardSale.Choice;
import com.exemplo.paivapack.core.ShardSale.Way;
import com.exemplo.paivapack.core.ShardSale.Why;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Os casos e limites são os da referência (Sparkling Mutuals 6.1.0). */
class ShardSaleTest {
    private static Way way(double ask, double bid, double essence, long amount, double week, double average) { return ShardSale.compare(ask, bid, essence, 1, amount, week, average).way(); }

    @Test
    void theReferenceCases() {
        assertEquals(Way.SALVAGE, way(120, 80, 100, 100, 14_000, 30_000));
        assertEquals(Way.OFFER, way(120, 80, 100, 100, 40_000, 30_000));
        assertEquals(Way.OFFER, way(300, 80, 100, 100, 14_000, 30_000));
        assertEquals(Way.SALVAGE, way(140, 80, 100, 1000, 700, 500));
        assertEquals(Way.OFFER, way(140, 80, 100, 10, 700, 500));
        assertEquals(Way.INSTANT, way(105, 100, 50, 10, 100, 1000));
        assertEquals(14_000.0 / 30_000, ShardSale.compare(120, 80, 100, 1, 100, 14_000, 30_000).ratio());
    }

    @Test
    void theLimitsAndTies() {
        assertEquals(Way.SALVAGE, way(100, 100, 100, 1, 9e9, 1), "empate em tudo: a essência");
        assertEquals(Way.SALVAGE, way(125, 80, 100, 1, 49, 100));
        assertEquals(Way.OFFER, way(125.01, 80, 100, 1, 49, 100));
        assertEquals(Way.OFFER, way(125, 80, 100, 1, 50, 100), "metade da média já não é pouco");
        assertEquals(Way.SALVAGE, way(150, 80, 100, 11, 70, 0));
        assertEquals(Way.OFFER, way(150.01, 80, 100, 11, 70, 0));
        assertEquals(Way.OFFER, way(150, 80, 100, 10, 70, 0), "um dia inteiro de procura ainda não é demais");
        assertEquals(Way.INSTANT, way(110, 100, 50, 1, 49, 100));
        assertEquals(Way.OFFER, way(110.01, 100, 50, 1, 49, 100));
        assertEquals(Way.OFFER, way(110, 100, 50, 1, 50, 100));
        assertEquals(Way.SALVAGE, way(110, 100, 100, 1, 49, 100), "no empate com vender na hora, a essência");
        assertEquals(Way.OFFER, way(120, 80, 100, 1000, Double.NaN, Double.NaN), "sem dado de procura, ela não pesa");
        assertEquals(Why.SMALL_GAIN_MANY, ShardSale.compare(140, 80, 100, 1, 1000, 700, 500).why());
        assertEquals(Why.SMALL_GAIN_SLOW, ShardSale.compare(120, 80, 100, 1, 100, 14_000, 30_000).why());
        Choice c = ShardSale.compare(200, 100, 10, 2, 3, 1000, 1000);
        assertEquals(600, c.best());
        assertEquals(600 * (1 - 0.0125), c.left());
        assertEquals(60, c.salvage());
        assertEquals(300, ShardSale.compare(105, 100, 50, 1, 3, 1, 1000).best());
        assertTrue(Double.isNaN(ShardSale.compare(1, 1, 1, 1, 1, 5, 0).ratio()));
        assertTrue(ShardSale.fresh(1000, 181_000) && !ShardSale.fresh(1000, 181_001) && !ShardSale.fresh(0, 10));
        assertEquals(List.of(1, 2, 4, 8, 16, 0), List.of("COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC").stream().map(ShardSale::essence).toList());
    }

    private static String product(String id, double ask, double bid, long week, long selling) {
        return "\"" + id + "\":{\"buy_summary\":[{\"pricePerUnit\":" + ask + ",\"amount\":10,\"orders\":1}],\"sell_summary\":[{\"pricePerUnit\":" + bid + ",\"amount\":10,\"orders\":1}],"
                + "\"quick_status\":{\"buyVolume\":" + selling + ",\"buyMovingWeek\":" + week + ",\"sellPrice\":" + bid + ",\"buyPrice\":" + ask + "}}";
    }

    private static String market(String skip) {
        StringBuilder all = new StringBuilder("{\"lastUpdated\":1234,\"products\":{" + product(ShardSale.ESSENCE, 100, 90, 1, 1));
        for (var c : SafariList.all()) if (!c.name().equals(skip)) all.append(',').append(product(Attributes.named(c.name()).id(), 120, 80, 19_000, 5_000));
        return all + "}}";
    }

    @Test
    void allThirtySeven() {
        for (var c : SafariList.all()) {
            Attributes.Shard s = Attributes.named(c.name());
            assertNotNull(s, c.name());
            assertEquals(c.tier(), s.rarity(), c.name());
            assertSame(s, Attributes.byId().get(s.id()));
        }
        Prices now = Prices.parse(market(""), "{}");
        assertEquals(1234, now.updated());
        assertEquals(14_000, now.demand("SHARD_FOXTROT"));
        assertTrue(Double.isNaN(now.demand("NADA")));
        assertTrue(Double.isNaN(Prices.parse(market("").replace("\"buyVolume\":5000,", ""), "{}").demand("SHARD_FOXTROT")), "sem um dos dois, não se sabe");
        List<ShardSale.Row> rows = ShardSale.all(now, Map.of("SHARD_FOXTROT", 5L, "SHARD_DOOMSPIRAL", 2L, "SHARD_WUMPA", 0L));
        assertEquals(37, rows.size());
        assertEquals("Doomspiral", rows.get(0).shard().name(), "o lote que rende mais primeiro");
        assertEquals(3200, rows.get(0).choice().salvage());
        assertEquals("Foxtrot", rows.get(1).shard().name());
        assertEquals(5, rows.get(1).own());
        assertEquals(1600, rows.get(2).choice().best(), "sem ter, o valor é de um só");
        assertEquals(-1, rows.stream().filter(r -> r.shard().name().equals("Macaw")).findFirst().orElseThrow().own());
        assertEquals(14_000, rows.get(0).choice().average(), 1e-6);
        assertTrue(Double.isNaN(ShardSale.all(Prices.parse(market("Wumpa"), "{}"), Map.of()).getFirst().choice().average()), "a média é dos 37 ou de nenhum");
        assertNull(ShardSale.all(Prices.parse(market("Wumpa"), "{}"), Map.of()).getLast().choice());
        assertTrue(ShardSale.all(null, Map.of()).stream().allMatch(r -> r.choice() == null));
    }

    @Test
    void whatTheBoxIsWorth() {
        Prices now = Prices.parse(market(""), "{}");
        var all = BoxWorth.of(now, Map.of("SHARD_FOXTROT", 10L, "SHARD_WUMPA", 11L, "SHARD_GROVE", 4L, "SHARD_MACAW", 0L, "NADA", 3L), Attributes.byId());
        assertEquals(List.of("Wumpa", "Foxtrot"), all.rows().stream().map(r -> r.shard().name()).toList());
        assertEquals(List.of("Grove"), all.priceless().stream().map(Attributes.Shard::name).toList());
        assertEquals(21 * 120, all.offer());
        assertEquals(21 * 80, all.instant());
        assertEquals(21 * 120 * (1 - 0.0125), all.left());
        assertFalse(all.rows().get(0).deep(), "só há compradores para dez");
        assertTrue(all.rows().get(1).deep());
        assertEquals(3, BoxWorth.of(null, Map.of("SHARD_FOXTROT", 1L, "SHARD_WUMPA", 1L, "SHARD_GROVE", 1L), Attributes.byId()).priceless().size());
    }
}
