package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.ShardStock.Book;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ShardStockTest {
    private static final Fusion.Table T = Fusion.Table.parse("S|A|A|5|1\nS|B|B|2|1\nS|Y|Y|5|0\nS|C|C|5|0\nF|2|2|0>1");

    @Test
    void aShardGoneFromEveryPageIsGone() {
        ShardStock s = new ShardStock();
        Book b = new Book();
        b.own.put("Y", 7L);
        assertTrue(s.page(b, 1, 2, Map.of("A", 3), true, 1));
        assertEquals(7, b.own("Y")); // só uma página: ainda não se sabe
        assertTrue(s.page(b, 2, 2, Map.of("B", 4), true, 2));
        assertEquals(0, b.own("Y"));
        assertFalse(s.page(b, 2, 2, Map.of("B", 4), true, 3));
        s.closed();
        s.page(b, 1, 1, Map.of("B", 4), false, 4); // com pesquisa, o resto só está escondido
        assertEquals(3, b.own("A"));
    }

    @Test
    void aFusionTakesItsInputs() {
        Book b = new Book();
        b.own.putAll(Map.of("A", 12L, "B", 5L));
        assertTrue(ShardStock.fused(b, T, 2, 2, Set.of(0, 1, 2), -1, -1));
        assertEquals(Map.of("A", 7L, "B", 3L, "Y", 2L), b.own);
        assertTrue(ShardStock.fused(b, T, 2, 4, Set.of(), 0, 1)); // dobrou, e as entradas vieram do plano
        assertEquals(Map.of("A", 2L, "B", 1L, "Y", 6L), b.own);
        assertFalse(b.unsure);
        assertFalse(ShardStock.fused(b, T, 2, 2, Set.of(0, 3, 2), -1, -1));
        assertTrue(b.unsure);
        assertEquals(8, b.own("Y"));
        assertEquals(2, b.own("A"));
    }

    @Test
    void theHuntingPace() {
        Book b = new Book();
        ShardStock.hunted(b, "A", 2, 1);
        ShardStock.hunted(b, "A", 1, 60_001);
        ShardStock.hunted(b, "A", 2, 120_001);
        assertEquals(90, b.hunts.get("A").hour(), 1e-9);
        ShardStock.hunted(b, "A", 5, 10_000_000);
        assertEquals(90, b.hunts.get("A").hour(), 1e-9);
        assertEquals(10, b.own("A"));
        assertTrue(Double.isNaN(new ShardStock.Hunt().hour()));
    }

    @Test
    void theLines() {
        assertEquals(new ForestText.Shard("Strongarm", 1), ForestText.caught("CAPTURE! You caught a Strongarm and gained a Strongarm Shard!"));
        assertEquals(new ForestText.Shard("Bal", 2), ForestText.caught("You caught x2 Bal Shards!"));
        assertEquals(new ForestText.Shard("Voracious Spider", 6), ForestText.sent("You sent 6 Voracious Spider Shards to your Hunting Box."));
        assertEquals(new ForestText.Shard("Invisibug", 1), ForestText.sent("You sent an Invisibug Shard to your Hunting Box."));
        assertEquals(new ForestText.Syphon("Essence of Ice", 2, 2, 1), ForestText.syphon("+2 Essence of Ice Attribute (Level 2) - 1 more to upgrade!"));
        assertEquals(new ForestText.Syphon("Essence of Ice", 43, 10, 0), ForestText.syphon("+43 Essence of Ice Attribute (Level 10) MAXED"));
        assertNull(ForestText.sent("You sent a trade request to Alguem."));
    }

    @Test
    void theLevels() {
        Attributes.Shard grove = Attributes.named("Grove");
        assertEquals(96, Attributes.toLevel(grove, 0, 0, 10));
        assertEquals(9, Attributes.toLevel(grove, 1, 1, 3) + 3); // falta 1 para o nível 2 e 5 para o 3
        assertEquals(0, Attributes.toLevel(grove, 4, 0, 4));
        assertEquals(grove, Attributes.skill("Nature Elemental"));
    }
}
