package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PriceKeyTest {
    private static final Prices PRICES = Prices.parse("{\"products\":{" + String.join(",", product("SHARD_GROVE"), product("ENCHANTMENT_SHARPNESS_6"), product("ENCHANTMENT_AIMING_5"),
            product("ENCHANTMENT_ULTIMATE_WISE_5"), product("ESSENCE_WITHER"), product("CARROT_ITEM"), product("MELON_BLOCK"), product("CORRUPTED_NETHER_STAR")) + "}}",
            "{\"BUILDER_MELON\":9,\"RUNE-BITE-2\":100,\"POTION-ARCHERY-4-ENHANCED\":5}");
    private static final Map<String, String> IDS = Map.of("Carrot", "CARROT_ITEM", "Melon", "BUILDER_MELON", "Nether Star", "NETHER_STAR", "Quest Paper", "QUEST_PAPER");

    private static String product(String id) { return "\"" + id + "\":{\"quick_status\":{\"sellPrice\":10,\"buyPrice\":12}}"; }

    private record Item(Map<String, String> texts, Map<String, Integer> counts, Map<String, Map<String, Integer>> levels) implements ItemTag.Source {
        @Override public String text(String name) { return texts.getOrDefault(name, ""); }
        @Override public int count(String name) { return counts.getOrDefault(name, 0); }
        @Override public Map<String, Integer> levels(String name) { return levels.getOrDefault(name, Map.of()); }
        @Override public List<String> list(String name) { return List.of(); }
        @Override public Map<String, String> gems() { return Map.of(); }
    }

    private static String of(String id, Map<String, String> texts, Map<String, Integer> counts, Map<String, Map<String, Integer>> levels) {
        Map<String, String> all = new java.util.HashMap<>(texts);
        all.put("id", id);
        return PriceKey.of(new Item(all, counts, levels));
    }

    private static String icon(String name) { return PriceKey.named(name, false, IDS::get, PRICES); }

    private static String book(String name) { return PriceKey.named(name, true, IDS::get, PRICES); }

    @Test void familiesThatShareOneId() {
        assertEquals("SHARD_GROVE", of("ATTRIBUTE_SHARD", Map.of(), Map.of(), Map.of("attributes", Map.of("nature_elemental", 1))));
        assertEquals("SHARD_VIPER", of("ATTRIBUTE_SHARD", Map.of(), Map.of(), Map.of("attributes", Map.of("hunters_fang", 1))));
        assertEquals("RUNE-BITE-2", of("RUNE", Map.of(), Map.of(), Map.of("runes", Map.of("BITE", 2))));
        assertEquals("POTION-ARCHERY-4-ENHANCED", of("POTION", Map.of("potion", "archery"), Map.of("potion_level", 4, "enhanced", 1), Map.of()));
        assertEquals("NEW_YEAR_CAKE-100", of("NEW_YEAR_CAKE", Map.of(), Map.of("new_years_cake", 100), Map.of()));
        assertEquals("FACTION_RABBIT_DUNE", of("FACTION_RABBIT", Map.of("faction_rabbit_id", "dune"), Map.of(), Map.of()));
        assertEquals("HYPERION", of("HYPERION", Map.of(), Map.of(), Map.of()));
        assertNull(of("", Map.of(), Map.of(), Map.of()));
    }

    @Test void bazaarIconsHaveOnlyAName() {
        assertEquals("SHARD_GROVE", icon("Grove Shard"));
        assertEquals("SHARD_GROVE", icon("SELL Grove Shard"));
        assertEquals("ESSENCE_WITHER", icon("BUY Wither Essence"));
        assertEquals("CARROT_ITEM", icon("Carrot x64"));
        assertEquals("ENCHANTMENT_SHARPNESS_6", book("Sharpness VI"));
        assertEquals("ENCHANTMENT_AIMING_5", book("Dragon Tracer V"));
        assertEquals("ENCHANTMENT_ULTIMATE_WISE_5", book("SELL Ultimate Wise V"));
        assertEquals("ENCHANTMENT_ULTIMATE_WISE_5", book("Wise V"));
    }

    @Test void twoItemsWithTheSameName() {
        assertEquals("MELON_BLOCK", icon("Melon"));
        assertEquals("CORRUPTED_NETHER_STAR", icon("Nether Star"));
    }

    /** Um botão de menu e um pet com os dados quebrados não têm nome na lista. */
    @Test void withoutAKeyThereAreNoParts() {
        assertEquals(List.of(), ItemTag.of(new Item(Map.of(), Map.of(), Map.of())).parts(PRICES));
        assertEquals(List.of(), ItemTag.of(new Item(Map.of("id", "PET", "petInfo", "quebrado"), Map.of(), Map.of())).parts(PRICES));
    }

    @Test void buttonsAreNotItems() {
        assertNull(icon("Go Back"));
        assertNull(icon("Quest Paper"));
        assertNull(icon(""));
        assertNull(book("Enchanted Book"));
        assertNull(book("Sharpness IX"));
    }
}
