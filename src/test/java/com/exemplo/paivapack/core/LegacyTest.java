package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LegacyTest {
    @Test
    void codesDoNotStickToNumbers() {
        String bar = Legacy.strip("§61,067/1,067❤     §a270§a❈ Defense     §b548/548✎ Mana     §73/5 Secrets");
        assertEquals(1067, StatusText.vitals(bar, null).health());
        assertEquals(1067, StatusText.vitals(bar, null).maxHealth());
        assertEquals(270, StatusText.vitals(bar, null).defense());
        assertEquals("3/5", DungeonText.secrets(bar));
    }

    @Test
    void boardLinesAsHypixelSendsThem() {
        assertEquals("12/23/26 m227P", Legacy.strip("§712/23/26 §8m22§87P"));
        assertEquals(" Dwarven Mines", Legacy.strip("§7 §2Dwarven M§2ines"));
        assertEquals("68,057,466", Legacy.strip("§668,057,4§666"));
        assertEquals("", Legacy.strip("§"));
        assertEquals("sem cor", Legacy.strip("sem cor"));
    }

    /** Os símbolos de hoje são letras do pacote de texturas do servidor. */
    @Test
    void signsOfTheServerPack() {
        String bar = Legacy.strip("§61,067/1,067\uE010     §a270\uE008 Defense     §b548/548\uE003 Mana");
        assertEquals(1067, StatusText.vitals(bar, null).health());
        assertEquals(270, StatusText.vitals(bar, null).defense());
        assertEquals("Dwarven Mines", SmallText.place(java.util.List.of("Purse: 1", Legacy.strip(" §7\uE067 §bDwarven Mines"))));
        assertEquals("§c10❤", Legacy.signs("§c10\uE010"));
        assertEquals("\uE0FF", Legacy.strip("\uE0FF"));
    }

    @Test
    void namesAsTheyAreToday() {
        assertEquals("Gravity 5", ItemNames.item("ENCHANTMENT_DRAGON_HUNTER_5"));
        assertEquals("Duplex", ItemNames.enchant("ultimate_reiterate"));
        assertEquals("Ultimate Wise 5", ItemNames.enchant("ENCHANTMENT_ULTIMATE_WISE_5"));
        assertEquals("Turbo-Wheat", ItemNames.enchant("turbo_wheat"));
        assertEquals("Looting", ItemNames.enchant("looting"));
        assertEquals("Mossybit Shard", ItemNames.item("SHARD_MOSSYBIT"));
        assertEquals("Raw Cod", ItemNames.item("RAW_FISH"));
    }
}
