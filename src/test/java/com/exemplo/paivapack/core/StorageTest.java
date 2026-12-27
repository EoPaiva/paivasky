package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class StorageTest {
    @Test void chestsOnTheIsland() {
        Storage s = new Storage();
        String far = Storage.island(-120, 70, 33);
        assertArrayEquals(new int[] {-120, 70, 33}, Storage.spot(far));
        assertNull(Storage.spot("Backpack 3"));
        s.put(far, Map.of("Enchanted Diamond", 64));
        s.put(Storage.island(4, 70, -9), Map.of("Enchanted Diamond", 5, "Coal", 1));
        s.put("Backpack 3", Map.of("Enchanted Diamond", 2));
        s = Storage.fromJson(s.toJson());
        assertEquals("Backpack 3", s.find("diamond", null).getFirst().page(), "primeiro o que se abre de longe");
        assertEquals(3, s.find("diamond", null).size());
        assertEquals(2, s.chests().size());
        assertTrue(s.forget(far));
        assertFalse(s.forget(far));
        assertEquals(2, s.find("diamond", null).size());
        assertTrue(Storage.fromJson("{\"Island 1 2\":{\"Coal\":1},\"Island a b c\":{\"Coal\":1}}").chests().isEmpty(), "lugar quebrado no arquivo não entra");
    }

    @Test void pages() {
        assertEquals("Ender Chest 3", Storage.page("Ender Chest (3/9)"));
        assertEquals("Ender Chest 3", Storage.page("Ender Chest ✦ (3/9)"));
        assertEquals("Backpack 12", Storage.page("Jumbo Backpack (Slot #12)"));
        assertNull(Storage.page("Storage"));
        assertEquals(3, Storage.enderPages("Ender Chest (2/3)"));
        assertEquals(9, Storage.enderPages("Ender Chest ✦ (3/9)"));
        assertEquals(0, Storage.enderPages("Jumbo Backpack (Slot #12)"));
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
