package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ItemsTest {
    private static final Prices PRICES = Prices.parse("""
            {"products":{"HOT_POTATO_BOOK":{"quick_status":{"sellPrice":100,"buyPrice":120}},"FUMING_POTATO_BOOK":{"quick_status":{"sellPrice":1000,"buyPrice":1500}},
            "RECOMBOBULATOR_3000":{"quick_status":{"sellPrice":6000,"buyPrice":7000}},"FIRST_MASTER_STAR":{"quick_status":{"sellPrice":50,"buyPrice":60}},
            "ENCHANTMENT_SHARPNESS_5":{"quick_status":{"sellPrice":10,"buyPrice":12}},"ENCHANTMENT_SHARPNESS_7":{"quick_status":{"sellPrice":500,"buyPrice":600}},
            "ENCHANTMENT_ULTIMATE_WISE_1":{"quick_status":{"sellPrice":10,"buyPrice":12}},"ENCHANTMENT_ULTIMATE_WISE_5":{"quick_status":{"sellPrice":0,"buyPrice":0}}}}""",
            "{\"HYPERION\":1000000,\"IMPLOSION_SCROLL\":3000}");

    @Test void roman() {
        assertEquals(7, Roman.of("VII"));
        assertEquals(49, Roman.of("XLIX"));
        assertEquals(12, Roman.of("12"));
        assertEquals(0, Roman.of("Minion"));
        assertEquals(0, Roman.of(""));
        assertEquals(0, Roman.of("IIII"));
    }

    @Test void buyPriceAndHighestLevel() {
        assertEquals(120, PRICES.buy("HOT_POTATO_BOOK"));
        assertEquals(1_000_000, PRICES.buy("HYPERION"));
        assertEquals(7, PRICES.highest("sharpness"));
        assertEquals(5, PRICES.highest("ultimate_wise"));
        assertEquals(0, PRICES.highest("nada"));
        assertTrue(PRICES.bazaar("HOT_POTATO_BOOK"));
        assertFalse(PRICES.bazaar("HYPERION"));
    }

    @Test void valueAddsWhatWasPutIn() {
        Map<String, Integer> counts = Map.of("rarity_upgrades", 1, "hot_potato_count", 12, "upgrade_level", 6);
        List<ItemValue.Part> parts = ItemValue.parts("HYPERION", k -> counts.getOrDefault(k, 0), Map.of("sharpness", 7, "ultimate_wise", 5),
                List.of("IMPLOSION_SCROLL"), PRICES);
        // 1M + 7000 + 10*120 + 2*1500 + 60 + 600 + 16*12 (não há o nível 5, então dezesseis do nível 1) + 3000
        // e as moedas da quarta e da quinta estrela
        assertEquals(1_000_000 + 7000 + 1200 + 3000 + 60 + 600 + 192 + 3000 + 35_000, ItemValue.sum(parts));
        assertTrue(parts.stream().anyMatch(p -> p.key().equals("FIRST_MASTER_STAR")), "no item de dungeon a sexta é Master Star");
        assertEquals("HYPERION", parts.getFirst().key());
    }

    /** A armadura da Crimson Isle tem dez estrelas só dela: nenhuma é Master Star. */
    @Test void crimsonStarsAreNotMasterStars() {
        Prices prices = Prices.parse("""
            {"products":{"HOT_CRIMSON_LEGGINGS":{"quick_status":{"sellPrice":1,"buyPrice":15000000}},"FIFTH_MASTER_STAR":{"quick_status":{"sellPrice":1,"buyPrice":104000000}},
            "FIRST_MASTER_STAR":{"quick_status":{"sellPrice":1,"buyPrice":13000000}},"ESSENCE_CRIMSON":{"quick_status":{"sellPrice":1,"buyPrice":1000}},
            "HEAVY_PEARL":{"quick_status":{"sellPrice":1,"buyPrice":300000}}}}""", "{}");
        List<ItemValue.Part> parts = ItemValue.parts("HOT_CRIMSON_LEGGINGS", k -> k.equals("upgrade_level") ? 10 : 0, Map.of(), List.of(), prices);
        assertTrue(parts.stream().noneMatch(p -> p.key().endsWith("_MASTER_STAR")), "" + parts);
        // 3.055 essências, 12 pérolas e as moedas que a melhoria cobra
        assertEquals(15_000_000 + 3_055_000 + 3_600_000 + 1_935_000, ItemValue.sum(parts));
    }

    @Test void barelySells() {
        Prices p = Prices.parse("""
            {"products":{"COAL":{"quick_status":{"sellPrice":1,"buyPrice":2,"sellMovingWeek":7000000,"buyMovingWeek":3500000}},
            "ODD":{"quick_status":{"sellPrice":1,"buyPrice":2,"sellMovingWeek":700,"buyMovingWeek":21}},
            "DEAD":{"quick_status":{"sellPrice":1,"buyPrice":2,"sellMovingWeek":0,"buyMovingWeek":0}}}}""", "{\"HYPERION\":5}");
        assertEquals(-1, p.slow("COAL", 71_680));
        assertEquals(500_000, p.slow("COAL", 600_000), 1e-6);
        assertEquals(3, p.slow("ODD", 1), 1e-9);
        assertEquals(0, p.slow("DEAD", 1));
        assertEquals(-1, p.slow("HYPERION", 1), "o leilão não tem essa conta");
        assertEquals(-1, PRICES.slow("HOT_POTATO_BOOK", 1), "sem os números da semana não há o que dizer");
    }

    @Test void damageOfEachStar() {
        assertEquals(0.75, DamageGap.stars(Tree.parse("{\"k\":\"HYPERION\",\"c\":{\"upgrade_level\":10}}")), 1e-9);
        assertEquals(0.2, DamageGap.stars(Tree.parse("{\"k\":\"BLADE_OF_THE_VOLCANO\",\"c\":{\"upgrade_level\":10}}")), 1e-9);
    }

    @Test void gemsBecomeProducts() {
        assertEquals(List.of("FINE_JASPER_GEM", "PERFECT_SAPPHIRE_GEM"),
                ItemValue.gems(Map.of("JASPER_0", "FINE", "COMBAT_0", "PERFECT", "COMBAT_0_gem", "SAPPHIRE")).stream().sorted().toList());
    }

    @Test void quality() {
        assertEquals("50/50 F7/M4", ItemFacts.quality(50, 7));
        assertEquals("30/50 E", ItemFacts.quality(30, 0));
        assertEquals("48/50 M7", ItemFacts.quality(48, 10));
        assertEquals("48/50", ItemFacts.quality(48, -1));
    }

    @Test void date() {
        assertEquals("12/03/2024", ItemFacts.date("", 1710244800000L));
        assertEquals("05/11/2020", ItemFacts.date("11/5/20 3:12 PM", 0));
        assertNull(ItemFacts.date("ontem", 0));
        assertNull(ItemFacts.date("", 0));
    }

    private static String tag(String title, String item, String name, String... lore) {
        SlotText.Tag t = SlotText.of(title, item, name, List.of(lore), k -> 0);
        return t == null ? null : t.text() + (t.max() ? "!" : "");
    }

    @Test void levelsOnSlots() {
        assertEquals("87", tag("Chest", "player_head", "[Lvl 87] Mole"));
        assertEquals("5", tag("Chest", "player_head", "⭐ [Lvl 5] Bee"));
        assertNull(tag("Chest", "player_head", "[Lvl 100] Tiger"));
        assertEquals("11", tag("Chest", "player_head", "Cobblestone Minion XI"));
        assertEquals("6", tag("Chest", "enchanted_book", "Enchanted Book", "Sharpness VI", "Increases…"));
        assertEquals("42", tag("Your Skills", "golden_hoe", "Farming XLII", "Progress to Level 43"));
        assertEquals("60!", tag("Your Skills", "stone_sword", "Combat 60", "Max Skill level reached!"));
        assertEquals("9!", tag("Mining Collections", "cobblestone", "Cobblestone IX", "COLLECTION MAXED OUT!"));
        assertEquals("3", tag("Farming Collections", "wheat", "Wheat III", "Progress to Wheat IV: 20%"));
        assertEquals("7", tag("Heart of the Mountain", "emerald", "Mining Speed", "Level 7/50"));
        assertEquals("50!", tag("Heart of the Mountain", "diamond", "Mining Speed", "Level 50"));
        assertEquals("12.5k", tag("Essence Shop", "player_head", "Wither Essence", "You currently own 12,500"));
        assertNull(tag("Chest", "diamond_sword", "Aspect of the End", "Damage: +100"));
        assertEquals("310", SlotText.of("Chest", "cake", "New Year Cake", List.of(), k -> k.equals("new_years_cake") ? 310 : 0).text());
        assertEquals("8", SlotText.of("Chest", "potion", "Speed VIII Potion", List.of(), k -> k.equals("potion_level") ? 8 : 0).text());
    }

    @Test void chocolate() {
        List<Terminal.Cell> cells = new ArrayList<>();
        cells.add(cell(4, "player_head", "CLICK ME!", ""));
        cells.add(cell(13, "player_head", "5,000 Chocolate", ""));
        cells.add(cell(28, "player_head", "Rabbit Bro - [10] Employee", "+10 Chocolate per second\n→ [11] +11 Chocolate per second\nCost\n4,000 Chocolate"));
        cells.add(cell(29, "player_head", "Rabbit Cousin - [10] Employee", "+20 Chocolate per second\n+22 Chocolate per second\nCost 6,000 Chocolate"));
        cells.add(cell(30, "player_head", "Rabbit Sis - [1] Employee", "+3 Chocolate per second\nCost 90,000 Chocolate"));
        cells.add(cell(45, "cocoa_beans", "Chocolate Production", "100.5 Chocolate per second\nTotal Multiplier: 1.5x"));
        List<Chocolate.Upgrade> all = Chocolate.upgrades(cells);
        assertEquals(List.of(29, 28, 30), all.stream().map(Chocolate.Upgrade::slot).toList()); // 3000, 4000 e 30000 por ponto
        assertEquals(5000, Chocolate.owned(cells));
        assertEquals(List.of(4), Chocolate.strays(cells));
        assertEquals(10, Chocolate.seconds(6000, cells), 0.1);
    }

    private static Terminal.Cell cell(int slot, String item, String name, String lore) {
        return new Terminal.Cell(slot, item, name + "\n" + lore, 1, false);
    }

    @Test void catalog() throws java.io.IOException {
        String skin = java.util.Base64.getEncoder().encodeToString("{\"url\":\"http://textures.minecraft.net/texture/3ac16b07\"}".getBytes());
        Catalog c = Catalog.parse(new java.io.StringReader("""
                {"success":true,"items":[{"id":"ENCHANTED_DIAMOND","item_model":"hypixel_skyblock:item/x","name":"§aEnchanted Diamond","material":"DIAMOND","glowing":true,"tier":"UNCOMMON","npc_sell_price":1280,"extra":{"a":[1]}},
                {"id":"RING","material":"SKULL_ITEM","durability":3,"skin":{"value":"%s","signature":"x"},"category":"ACCESSORY",
                 "requirements":[{"type":"SLAYER","slayer_boss_type":"zombie","level":7},{"type":"HEART_OF_THE_MOUNTAIN","tier":5},{"type":"NOVO","x":{"y":1}}],"obtainment":"Upgrade unlocked from {recipe_unlock:RING}."},
                {"id":"BOOT","name":"Boot","material":"LEATHER_BOOTS","color":"139,0,255"}]}""".formatted(skin)));
        assertEquals(1280, c.get("ENCHANTED_DIAMOND").npc());
        assertEquals("Enchanted Diamond", c.get("ENCHANTED_DIAMOND").name());
        assertEquals("3ac16b07", c.get("RING").skin());
        assertEquals("Ring", c.get("RING").name());
        assertEquals("hypixel_skyblock:item/x", c.get("ENCHANTED_DIAMOND").model());
        assertTrue(Catalog.fromText("A\tA\tPAPER\t0\t\t-1\t\tRARE\t\t1\t0\n").entries().isEmpty(), "a lista guardada antes dos desenhos é buscada de novo");
        assertEquals("slayer zombie 7;hotm 5", c.get("RING").needs());
        assertTrue(c.get("RING").crafted() && !c.get("BOOT").crafted());
        assertEquals(0x8B00FF, c.get("BOOT").color());
        Catalog again = Catalog.fromText(c.toText() + "quebrado\n");
        assertEquals(List.copyOf(c.entries()), List.copyOf(again.entries()));
        assertEquals("ENCHANTED_DIAMOND", c.find("diam ench").getFirst().id());
        assertEquals("golden_shovel", Catalog.legacy("GOLD_SPADE"));
        assertEquals("wooden_sword", Catalog.legacy("WOOD_SWORD"));
        assertEquals("gold_ingot", Catalog.legacy("GOLD_INGOT"));
        assertEquals("golden_horse_armor", Catalog.legacy("GOLD_BARDING"));
        assertEquals("skull", Catalog.legacy("SKULL_ITEM"));
    }

    @Test void storageButtons() {
        assertEquals("Ender Chest 2", Storage.button("Ender Chest Page 2"));
        assertEquals("Backpack 11", Storage.button("Backpack Slot 11"));
        assertNull(Storage.button("Close"));
    }

    @Test void museumNames() {
        Museum museum = new Museum();
        museum.page(Map.of("Aspect of the End", false, "Livid Dagger", true));
        assertEquals(Boolean.FALSE, museum.donated("Sharp Aspect of the End ✪✪✪"));
        assertEquals(Boolean.TRUE, museum.donated("Fabled Livid Dagger"));
        assertNull(museum.donated("Dirt"));
        assertEquals(Boolean.FALSE, Museum.fromJson(museum.toJson()).donated("Aspect of the End"));
        assertNull(Museum.fromJson("quebrado").donated("Aspect of the End"));
    }
}
