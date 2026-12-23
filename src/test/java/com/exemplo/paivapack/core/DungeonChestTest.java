package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class DungeonChestTest {
    private static final Prices PRICES = Prices.parse("""
            {"products":{"ESSENCE_WITHER":{"quick_status":{"sellPrice":3000}},
            "ENCHANTMENT_ULTIMATE_REND_1":{"quick_status":{"sellPrice":50000}},
            "ENCHANTMENT_FEATHER_FALLING_6":{"quick_status":{"sellPrice":700}}}}""",
            "{\"NECRON_HANDLE\":400000000,\"SPIRIT_DECOY\":10,\"MASTER_SKULL_TIER_1\":5,\"SHARD_WITHER\":100}");

    @Test
    void namesBecomeCodes() {
        assertEquals(36_000, DungeonChest.worth("Wither Essence x12", PRICES));
        assertEquals(50_000, DungeonChest.worth("Enchanted Book (Rend I)", PRICES));
        assertEquals(700, DungeonChest.worth("Enchanted Book (Feather Falling VI)", PRICES));
        assertEquals(400_000_000, DungeonChest.worth("Necron's Handle", PRICES));
        assertEquals(10, DungeonChest.worth("Spirit Stone", PRICES));
        assertEquals(5, DungeonChest.worth("Master Skull - Tier 1", PRICES));
        assertEquals(200, DungeonChest.worth("Wither Shard x2", PRICES));
        assertEquals(0, DungeonChest.worth("Coisa Nova", PRICES));
    }

    @Test
    void valueAndCost() {
        List<String> lore = List.of("Contents", "Enchanted Book (Rend I)", "Wither Essence x10", "", "Cost", "2,000,000 Coins", "", "Click to open!");
        assertEquals(80_000, DungeonChest.contents(lore, PRICES));
        assertEquals(2_000_000, DungeonChest.cost(lore));
        assertEquals(0, DungeonChest.cost(List.of("Contents", "Wither Essence x10", "", "Cost", "FREE")));
        assertTrue(DungeonChest.is("Bedrock"));
        assertTrue(DungeonChest.is("Wood Chest"));
        assertFalse(DungeonChest.is("Large Chest"));
    }
}
