package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.Cofl.Span;
import java.util.List;
import org.junit.jupiter.api.Test;

class CoflTest {
    @Test
    void addresses() {
        assertEquals("https://sky.coflnet.com/api/item/price/HYPERION", Cofl.summary("HYPERION"));
        assertEquals("https://sky.coflnet.com/api/item/price/PET_ENDER_DRAGON/history/week?Rarity=EPIC", Cofl.history("PET-ENDER_DRAGON-EPIC", Span.WEEK));
        assertEquals("https://sky.coflnet.com/item/PET_BEE?Rarity=RARE", Cofl.page("PET-BEE-RARE"));
        assertEquals("https://sky.coflnet.com/api/auctions/uid/186ffcbe38f1/sold", Cofl.sales("a652c225-7ac4-489d-a806-186ffcbe38f1"));
        assertTrue(Cofl.known("INK_SACK:3"));
        assertFalse(Cofl.known("../x"));
        assertFalse(Cofl.known(null));
        assertTrue(Cofl.known("PET-BEE-RARE"));
        for (String broken : new String[] {"PET-", "PET-BEE", "PET--RARE", "PET-BEE-"}) assertFalse(Cofl.known(broken), broken);
    }

    @Test
    void history() {
        // O Bazar manda do mais novo para o mais antigo
        List<Cofl.Point> all = Cofl.readHistory("""
                [{"min":3,"max":5,"avg":4,"volume":10,"time":"2026-12-23T10:00:00"},{"min":1,"max":2,"avg":1.5,"volume":7,"time":"2026-12-22T10:00:00"},
                 {"min":0,"max":0,"avg":0,"volume":0,"time":"2026-12-21T10:00:00"}]""");
        assertEquals(2, all.size());
        assertEquals(1.5, all.getFirst().average());
        assertEquals(86400, all.get(1).time() - all.getFirst().time());
    }

    @Test
    void answers() {
        assertEquals(1096000000, Cofl.readSummary("{\"min\":487000000,\"median\":1096000000,\"mean\":962249424.2,\"mode\":1,\"volume\":100.5,\"max\":3000000000}").median());
        assertNull(Cofl.readSale("[]"));
        assertEquals(200, Cofl.readSale("[{\"highestBid\":100,\"timestamp\":\"2026-12-01T00:00:00\"},{\"highestBid\":200,\"timestamp\":\"2026-12-05T00:00:00\"}]").coins());
        Cofl.Recipe r = Cofl.readRecipe("{\"A1\":\"GIANT_FRAGMENT_LASER:1\",\"A2\":\"GIANT_FRAGMENT_LASER:2\",\"B2\":\"INK_SACK:3:32\",\"C3\":\"\"}");
        assertEquals(3, r.total().get("GIANT_FRAGMENT_LASER"));
        assertEquals(new Cofl.Part("INK_SACK:3", 32), r.cells().get(4));
        assertNull(r.cells().get(8));
        assertNull(Cofl.readRecipe("{}"));
    }

    @Test
    void words() {
        assertEquals("há 12 dias", Cofl.ago(0, 12 * 86400));
        assertEquals(List.of(200.0, 400.0, 600.0, 800.0), Cofl.ticks(150, 900, 5));
    }
}
