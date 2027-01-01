package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class ItemPageTest {
    private static final String TIGER = "{\"displayname\":\"§7[Lvl {LVL}] §6Tiger\",\"lore\":[\"§7Strength: §c+{STRENGTH}\",\"§7Gain §c+{0}%  Ferocity§7.\",\"§7Nada: {9}\",\"\"]}";
    private static final String NUMBERS = "{\"TIGER\":{\"LEGENDARY\":{\"1\":{\"otherNums\":[0.3],\"statNums\":{\"STRENGTH\":5.1}},\"100\":{\"otherNums\":[30],\"statNums\":{\"STRENGTH\":15}}}},"
            + "\"GOLDEN_DRAGON\":{\"LEGENDARY\":{\"1\":{\"otherNums\":[],\"statNums\":{\"STRENGTH\":25}},\"100\":{\"otherNums\":[],\"statNums\":{\"STRENGTH\":50}},\"stats_levelling_curve\":\"101:200:1\"}},"
            + "\"X\":{\"EPIC\":{\"1\":{\"otherNums\":[],\"statNums\":{\"STRENGTH\":-2}},\"100\":{\"otherNums\":[],\"statNums\":{\"STRENGTH\":-50}}}}}";

    @Test
    void everyKindOfItemHasItsFile() {
        assertEquals("HYPERION", ItemPage.file("HYPERION", false, ""));
        assertEquals("SHARPNESS;7", ItemPage.file("ENCHANTMENT_SHARPNESS_7", false, ""));
        assertEquals("ULTIMATE_WISE;5", ItemPage.file("ENCHANTMENT_ULTIMATE_WISE_5", false, ""));
        assertEquals("INK_SACK-3", ItemPage.file("INK_SACK:3", false, ""));
        assertEquals("ENDER_DRAGON;4", ItemPage.file("PET-ENDER_DRAGON", true, "LEGENDARY"));
        for (String bad : new String[] {"../a", "A/B", "A?b", "", "SHARD_GROVE"}) assertEquals("", ItemPage.file(bad, false, ""), bad);
        assertEquals("", ItemPage.file("PET-TIGER", true, ""), "sem raridade não há arquivo");
    }

    @Test
    void aPetShowsTheNumbersOfItsLevel() {
        assertEquals(List.of("§7[Lvl 100] §6Tiger", "§7Strength: §c+15", "§7Gain §c+30%  Ferocity§7.", "§7Nada: ?"), ItemPage.read(TIGER, "TIGER;4", NUMBERS, 100).lines());
        assertEquals(List.of("§7[Lvl 1] §6Tiger", "§7Strength: §c+5.1", "§7Gain §c+0.3%  Ferocity§7.", "§7Nada: ?"), ItemPage.read(TIGER, "TIGER;4", NUMBERS, 1).lines());
        assertEquals("§7Strength: §c+10.1", ItemPage.read(TIGER, "TIGER;4", NUMBERS, 51).lines().get(1));
        assertEquals("§7Strength: §c-50", ItemPage.read(TIGER, "X;3", NUMBERS, 100).lines().get(1));
    }

    @Test
    void theDragonsOnlyGrowAfterLevelOneHundred() {
        assertEquals("§7Strength: §c+25", ItemPage.read(TIGER, "GOLDEN_DRAGON;4", NUMBERS, 100).lines().get(1));
        assertEquals("§7Strength: §c+50", ItemPage.read(TIGER, "GOLDEN_DRAGON;4", NUMBERS, 200).lines().get(1));
    }

    @Test
    void theOfficialListIsEnoughUntilTheTextArrives() {
        var e = new Catalog.Entry("HYPERION", "Hyperion", "IRON_SWORD", 0, "", -1, false, "LEGENDARY", "SWORD", 0, 0, "", "cata 7", true, "", "DAMAGE=260;WALK_SPEED=-5");
        assertEquals(List.of("§6Hyperion", "§7Damage: §a+260", "§7Walk Speed: §a-5", "§c" + Words.t("Precisa de ", "Requires ") + "Catacombs 7", "§6§lLEGENDARY SWORD"), ItemPage.plain("Hyperion", "§6", e).lines());
        assertEquals(List.of("§6Tiger"), ItemPage.plain("Tiger", "§6", null).lines());
    }
}
