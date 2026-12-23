package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class ForestTest {
    @Test void trees() {
        assertEquals(new ForestText.Tree("Fig", 88), ForestText.tree("FIG TREE 88%"));
        assertNull(ForestText.tree("Fig 88%"));
        assertEquals(new ForestText.Gift("Fig", 0.152), ForestText.gift("                 You helped cut 15.2% of the Fig Tree."));
        assertEquals(140, ForestText.whispers("Forest Essence x4\nForest Whispers x40\nDesert Whispers x100\nTender Wood x0-2"));
        assertEquals("Enchanted Book (First Impression I)", ForestText.rare("          Enchanted Book (First Impression I) (0.4%)"));
        assertNull(ForestText.rare("                          Stretching Sticks (20%)"));
        assertEquals("Phanflare", ForestText.phantom("A Phanflare fell from the Tree!"));
        assertTrue(ForestText.felled("TIMBER! You felled the entire Fig Tree!"));
    }

    @Test void sweep() {
        assertEquals(314.5, ForestText.sweep(List.of("Stats:", " Speed: 100", " Sweep: ∮314.5")));
        assertEquals(0, ForestText.sweep(List.of("Stats:")));
        assertEquals(new ForestText.Cut(18.13, ""), ForestText.cut("  Fig Tree Toughness: 3.5 18.13 Logs"));
        assertEquals(new ForestText.Cut(9.02, ""), ForestText.cut("  Axe throw: -50% Sweep 9.02 Logs"));
        assertEquals(new ForestText.Cut(9.1, "Cut the trunk first"), ForestText.cut("  Wrong Style: -50% Sweep 9.1 Logs Cut the trunk first!!"));
        assertNull(ForestText.cut("Ana: 9.1 Logs"));
        assertEquals(8, ForestText.logs("Fig", 42));
        assertEquals(20, ForestText.logs("Mangrove", 5000));
        assertEquals(0, ForestText.logs("Helix", 149));
        assertEquals(6, ForestText.logs("Oak", 5));
        assertEquals(0, ForestText.logs("Oak", 0));
    }

    @Test void shards() {
        assertEquals(new ForestText.Shard("Bal", 2), ForestText.shard("You caught x2 Bal Shards!"));
        assertEquals(new ForestText.Shard("Invisibug", 1), ForestText.shard("You caught an Invisibug Shard!"));
        assertEquals(new ForestText.Shard("Water Snake", 3), ForestText.shard("\uE025 GOOD CATCH! You caught Water Snake Shard x3!"));
        assertEquals(new ForestText.Shard("Shinyfish", 1), ForestText.shard("\uE025 GOOD CATCH! You caught an a Shinyfish Shard!"));
        assertEquals(new ForestText.Shard("Mossybit", 2), ForestText.shard("LOOT SHARE You received 2 Mossybit Shards for assisting FallenYeti!"));
        assertEquals(new ForestText.Shard("Parakeet", 2), ForestText.shard("LOOT SHARE! You received 2x Parakeet Shard from meowgirlemily catching a Parakeet!"));
        assertEquals(new ForestText.Shard("Haggard", 3), ForestText.shard("CHARM! You charmed the Haggard and received 3 Haggard Shards!"));
        assertEquals(new ForestText.Shard("Bolt", 2), ForestText.fused("FUSION! You obtained Bolt Shard x2! NEW!"));
        assertEquals(new ForestText.Shard("Tadgang", 1), ForestText.fused("FUSION! You obtained a Tadgang Shard!"));
        assertNull(ForestText.shard("Ana: You caught x2 Bal Shards!"));
    }

    @Test void attributes() {
        assertEquals("SHARD_GROVE", Attributes.named("Grove Shard x3").id());
        var held = Attributes.held("Grove", List.of("Nature Elemental II (Forest)", "", "Owned: 9 Shards", "Syphon 5 shards to level up!"));
        assertEquals(2, held.level());
        assertTrue(held.ready());
        // comum: 5+6+7+8+10+14+18+24 menos os 9 guardados
        assertEquals(83, Attributes.left(held));
        assertEquals(9, Attributes.held("Nature Elemental IX", List.of("Syphon 24 shards to level up!")).level());
        assertEquals(0, Attributes.left(Attributes.held("Nature Elemental X", List.of())));
        assertNull(Attributes.held("Advanced Mode", List.of()));
    }

    @Test void beacon() {
        assertEquals(new Tuner.Now("color", 3), Tuner.now(List.of("Tune", "Current color: Light Blue")));
        assertEquals(new Tuner.Now("speed", 2), Tuner.now(List.of("Current speed: 3")));
        assertEquals(new Tuner.Now("pitch", 0), Tuner.now(List.of("Current pitch: Low")));
        assertNull(Tuner.now(List.of("Current speed: 0")));
        assertEquals(-2, Tuner.clicks(1, 12, 13));
        assertEquals(6, Tuner.clicks(0, 6, 13));
        for (int s = 0; s < 5; s++) assertEquals(s, Tuner.speed(52 - 10 * s));
        assertEquals(-1, Tuner.speed(200));
        assertEquals(1, Tuner.tone(0.7936508F));
        assertEquals(-1, Tuner.tone(1));
    }
}
