package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.ShardSell.Way;
import org.junit.jupiter.api.Test;

class ShardSellTest {
    private static String product(String id, double ask, double bid, int wanted, long week) {
        return "\"" + id + "\":{\"buy_summary\":[" + (ask > 0 ? "{\"pricePerUnit\":" + ask + ",\"amount\":500,\"orders\":1}" : "") + "],\"sell_summary\":[" + (bid > 0 ? "{\"pricePerUnit\":" + bid + ",\"amount\":" + wanted + ",\"orders\":1}" : "") + "],"
                + "\"quick_status\":{\"buyVolume\":1,\"buyMovingWeek\":" + week + ",\"sellMovingWeek\":1,\"sellPrice\":" + bid + ",\"buyPrice\":" + ask + "}}";
    }

    private static ShardSell.Advice grove(double ask, double bid, int wanted, long week, long own) {
        return ShardSell.of(Prices.parse("{\"products\":{" + product("SHARD_GROVE", ask, bid, wanted, week) + "}}", "{}"), "SHARD_GROVE", "COMMON", own);
    }

    @Test
    void theStarIsForAGainThatComesSoon() {
        var a = grove(100_000, 60_000, 500, 1680, 4); // 10 por hora
        assertEquals(Way.OFFER, a.way());
        assertEquals(395_000, a.offer(), 1e-6);
        assertEquals(237_000, a.instant(), 1e-6);
        assertEquals(0.4, a.hours(), 1e-9);
        assertEquals(a.offer(), a.best());
    }

    @Test
    void smallGainsAndSlowOnesAreSoldNow() {
        assertEquals(Way.INSTANT, grove(104_000, 100_000, 500, 1680, 4).way(), "menos de 10 por cento");
        assertEquals(Way.INSTANT, grove(300, 100, 500, 1680, 4).way(), "o dobro de quase nada");
        assertEquals(Way.INSTANT, grove(100_000, 60_000, 500, 1680, 241).way(), "mais de um dia esperando");
        assertEquals(Way.OFFER, grove(100_000, 60_000, 500, 1680, 240).way());
        assertEquals(Way.INSTANT, grove(9_000_000, 60_000, 500, 0, 4).way(), "preço alto que ninguém paga");
        assertTrue(Double.isInfinite(grove(9_000_000, 60_000, 500, 0, 4).hours()));
    }

    @Test
    void sellingNowOnlyReachesWhoIsWaiting() {
        var a = grove(66_000, 60_000, 2, 16_800, 10);
        assertEquals(2 * 60_000 * 0.9875, a.instant(), 1e-6);
        assertEquals(Way.OFFER, a.way());
        assertEquals(Way.OFFER, grove(66_000, 0, 0, 16_800, 10).way(), "sem ninguém querendo agora");
        assertEquals(Way.INSTANT, grove(0, 60_000, 50, 16_800, 10).way(), "sem anúncio para comparar");
    }

    @Test
    void withoutAPriceThereIsNothingToSay() {
        assertNull(grove(0, 0, 0, 0, 4));
        assertNull(grove(100, 50, 5, 5, 0));
        assertNull(ShardSell.of(null, "SHARD_GROVE", "COMMON", 4));
    }

    @Test
    void aSafariShardCanBeWorthMoreAsEssence() {
        Attributes.Shard s = Attributes.named("Foxtrot");
        String market = "{\"products\":{" + product(s.id(), 100, 80, 500, 16_800) + "," + product(ShardSale.ESSENCE, 5_000, 4_000, 500, 16_800) + "," + product("SHARD_GROVE", 100, 80, 500, 16_800) + "}}";
        assertEquals(Way.ESSENCE, ShardSell.of(Prices.parse(market, "{}"), s.id(), s.rarity(), 3).way());
        assertEquals(Way.INSTANT, ShardSell.of(Prices.parse(market, "{}"), "SHARD_GROVE", "COMMON", 3).way(), "só os do Safari viram essência");
    }
}
