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
    void whatIsKeptAfterTheFees() {
        Prices all = Prices.parse("{\"products\":{\"ESSENCE_WITHER\":{\"quick_status\":{\"sellPrice\":3000,\"buyPrice\":4000}}}}", "{\"NECRON_HANDLE\":400000000,\"SPIRIT_DECOY\":1000}");
        assertEquals(3000, all.kept(false, false).of("ESSENCE_WITHER"));
        assertEquals(4000, all.kept(true, false).of("ESSENCE_WITHER"));
        assertEquals(2962.5, all.kept(false, true).of("ESSENCE_WITHER"), 0.001);
        assertEquals(386_000_000, all.kept(false, true).of("NECRON_HANDLE"), 0.001);
        assertEquals(990, all.kept(true, true).of("SPIRIT_DECOY"), 0.001);
        assertEquals(4000, all.kept(false, true).buy("ESSENCE_WITHER"), "o preço de comprar não muda");
    }

    @Test
    void eachItemKnowsItsCode() {
        assertEquals(List.of("PET-SPIRIT-LEGENDARY", "ESSENCE_WITHER", "COISA_NOVA"), bedrock("LEGENDARY", true).sorted().stream().map(DungeonChest.Item::key).toList());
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

    private static final Prices MORE = Prices.parse("""
            {"products":{"ESSENCE_WITHER":{"quick_status":{"sellPrice":3000}},"DUNGEON_CHEST_KEY":{"quick_status":{"sellPrice":300000}}}}""",
            "{\"PET-SPIRIT-LEGENDARY\":9000000,\"PET-SPIRIT-EPIC\":1000000}");
    private static final List<String> BEDROCK = List.of("Contents", "Wither Essence x10", "[Lvl 1] Spirit", "Coisa Nova", "", "Cost", "2,000,000 Coins", "Dungeon Chest Key", "", "Click to open!");

    private static DungeonChest.Chest bedrock(String tier, boolean essence) { return DungeonChest.read("Bedrock Chest", BEDROCK, l -> tier, MORE, essence); }

    @Test
    void aWholeChestIsAddedUpItemByItem() {
        DungeonChest.Chest c = bedrock("LEGENDARY", true);
        assertEquals(List.of("[Lvl 1] Spirit", "Wither Essence x10", "Coisa Nova"), c.sorted().stream().map(DungeonChest.Item::name).toList());
        assertTrue(c.key());
        assertEquals(2_300_000, c.cost(), "as moedas e a chave");
        assertEquals(9_030_000 - 2_300_000, c.profit());
    }

    @Test
    void thePetIsPricedByItsRarityAndEssenceCanBeLeftOut() {
        assertEquals(1_030_000, bedrock("EPIC", true).value());
        assertEquals(9_000_000, bedrock("LEGENDARY", false).value());
        assertEquals(2, bedrock("LEGENDARY", false).items().size());
    }

    @Test
    void theKeyOnlyCountsWhenItIsPartOfTheCost() {
        assertFalse(DungeonChest.needsKey(List.of("Contents", "Dungeon Chest Key", "", "Cost", "FREE")));
        assertTrue(DungeonChest.needsKey(BEDROCK));
    }
}
