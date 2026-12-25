package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.io.StringReader;
import java.util.Map;
import org.junit.jupiter.api.Test;

class StarsTest {
    private static final String LIST = """
            {"items":[{"id":"CRIMSON_CHESTPLATE","name":"Crimson Chestplate","material":"LEATHER_CHESTPLATE","upgrade_costs":[
            [{"type":"ESSENCE","essence_type":"CRIMSON","amount":30}],
            [{"type":"ESSENCE","essence_type":"CRIMSON","amount":70},{"type":"ITEM","item_id":"HEAVY_PEARL","amount":2}]]},
            {"id":"DIRT","name":"Dirt","material":"DIRT"}]}""";

    @Test
    void readsTheOfficialCostsAndKeepsThemInTheFile() throws IOException {
        Catalog kept = Catalog.fromText(Catalog.parse(new StringReader(LIST)).toText());
        String costs = kept.get("CRIMSON_CHESTPLATE").stars();
        assertEquals("ESSENCE_CRIMSON:30;ESSENCE_CRIMSON:70,HEAVY_PEARL:2", costs);
        assertEquals("", kept.get("DIRT").stars());
        assertEquals(2, Stars.most(costs));
        assertEquals(0, Stars.most(""));
    }

    @Test
    void addsUpWhatIsLeft() {
        String costs = "ESSENCE_CRIMSON:30;ESSENCE_CRIMSON:70,HEAVY_PEARL:2";
        assertEquals(Map.of("ESSENCE_CRIMSON", 100, "HEAVY_PEARL", 2), Stars.between(costs, 0, 5));
        assertEquals(Map.of("ESSENCE_CRIMSON", 30), Stars.between(costs, 0, 1));
        assertEquals(Map.of(), Stars.between(costs, 2, 5));
        Prices prices = Prices.parse("{\"products\":{\"ESSENCE_CRIMSON\":{\"quick_status\":{\"sellPrice\":900,\"buyPrice\":1000}}}}", "{}");
        assertEquals(30_000, Stars.coins(Stars.between(costs, 0, 1), prices));
        assertEquals(0, Stars.coins(Stars.between(costs, 0, 2), prices), "sem o preço da pérola não há total");
    }
}
