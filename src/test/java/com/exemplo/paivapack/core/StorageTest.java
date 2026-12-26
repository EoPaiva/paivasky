package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class StorageTest {
    @Test void pages() {
        assertEquals("Ender Chest 3", Storage.page("Ender Chest (3/9)"));
        assertEquals("Ender Chest 3", Storage.page("Ender Chest ✦ (3/9)"));
        assertEquals("Backpack 12", Storage.page("Jumbo Backpack (Slot #12)"));
        assertNull(Storage.page("Storage"));
        assertEquals("/echest 3", Storage.command("Ender Chest 3"));
        assertEquals("/backpack 12", Storage.command("Backpack 12"));
    }

    @Test void findsInOrderAndSkipsTheOpenOne() {
        Storage s = new Storage();
        s.put("Backpack 10", Map.of("Enchanted Diamond", 5));
        s.put("Backpack 2", Map.of("Enchanted Diamond", 64, "Diamond Block", 3, "Dirt", 9));
        s.put("Ender Chest 1", Map.of("Diamond Sword", 1));
        assertEquals(List.of(new Storage.Hit("Ender Chest 1", 1), new Storage.Hit("Backpack 2", 67),
                new Storage.Hit("Backpack 10", 5)), s.find("diamond", null));
        assertEquals(2, s.find("diamond", "Backpack 2").size());
        assertEquals(List.of(), s.find("  ", null));
    }

    @Test void newContentReplacesOld() {
        Storage s = new Storage();
        assertTrue(s.put("Backpack 2", Map.of("Dirt", 9)));
        assertFalse(s.put("Backpack 2", Map.of("Dirt", 9)));
        assertTrue(s.put("Backpack 2", Map.of()));
        assertEquals(List.of(), s.find("dirt", null));
    }

    @Test void survivesRestart() {
        Storage s = new Storage();
        s.put("Backpack 2", Map.of("Dirt", 9));
        assertEquals(1, Storage.fromJson(s.toJson()).find("dirt", null).size());
        assertEquals(List.of(), Storage.fromJson("{quebrado").find("dirt", null));
        assertEquals(List.of(), Storage.fromJson("{\"Backpack 2\":null,\"lixo\":{\"Dirt\":1}}").find("dirt", null));
    }

    @Test
    void saysWhereOneIsKept() {
        Storage storage = new Storage();
        storage.put("Backpack 3", java.util.Map.of("Heroic Shadow Fury ✪✪", 1, "Bonzo's Mask", 1));
        assertEquals("Backpack 3", storage.holding("Shadow Fury"));
        assertEquals("Backpack 3", storage.holding("Bonzo's Mask"));
        assertNull(storage.holding("Bonzo's Staff"));
    }
}
