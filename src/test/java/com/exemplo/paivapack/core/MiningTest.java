package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MiningTest {
    @Test void fetchurAndPuzzler() {
        assertEquals("Lã vermelha (Red Wool)", MiningText.fetchur("[NPC] Fetchur: theyre red and soft"));
        assertNull(MiningText.fetchur("[NPC] Fetchur: hi i want minerals"));
        assertArrayEquals(new int[] {181, 195, 137}, MiningText.puzzler("[NPC] Puzzler: ▲▲▲▲▲▲▼▼▼▼"));
        assertArrayEquals(new int[] {183, 195, 135}, MiningText.puzzler("[NPC] Puzzler: ◀◀◀▶▲▲▲▼▼▼"));
        assertNull(MiningText.puzzler("[NPC] Puzzler: oi"));
    }

    @Test void powderFromChests() {
        assertEquals(Map.entry("Gemstone", 1234), MiningText.powder("    Gemstone Powder x1,234"));
        assertNull(MiningText.powder("Party > Ana: Gemstone Powder x1"));
    }

    @Test void alerts() {
        assertEquals("Goblin dourado!", MiningText.alert("A Golden Goblin has spawned!"));
        assertEquals("Portal do Mineshaft!", MiningText.alert("WOW! You found a Glacite Mineshaft portal!"));
        assertEquals("Comissão pronta!", MiningText.alert("GOBLIN SLAYER Commission Complete! Visit the King to claim your rewards!"));
        assertEquals("Mining Speed Boost voltou", MiningText.alert("Mining Speed Boost is now available!"));
        assertNull(MiningText.alert("Party > Ana: A Golden Goblin has spawned!"));
    }

    @Test void coldAndHeat() {
        assertEquals(37, MiningText.cold(List.of("07/08/26 mini1", "Cold: -37❄")));
        assertEquals(0, MiningText.cold(List.of("Purse: 1")));
        assertEquals(88, MiningText.heat(List.of("Heat: 88♨")));
        assertEquals(0, MiningText.heat(List.of("Heat: IMMUNE")));
    }

    @Test void hollowsPlaces() {
        assertEquals("Mines of Divan", Hollows.placeFromChat("[NPC] Keeper of Gold: bring me a Jade Crystal"));
        assertEquals("Jungle Temple", Hollows.placeFromChat("[NPC] Kalhuiki Door Guardian: This temple is locked."));
        assertEquals("Goblin Queen's Den", Hollows.place(List.of("Purse: 5", " ⏣ Goblin Queen's Den")));
        assertNull(Hollows.place(List.of(" ⏣ Crystal Hollows")));
        assertEquals(0.5, Hollows.map(512.5), 0.001);
        assertEquals(1, Hollows.map(900), 0.001);
    }

    @Test void metalDetectorFindsTheChest() {
        assertEquals(79.2, MetalDetector.distance("❤ 5,000   TREASURE: 79.2m   ✎ 100"), 0.001);
        assertTrue(MetalDetector.distance("❤ 5,000") < 0);
        MetalDetector detector = new MetalDetector();
        detector.keeper("Keeper of Diamond", 500, 100, 500);
        int[] chest = {533 - 38, 100 - 22, 503 + 26};
        detector.measure(round(chest, 500, 80, 500), 500, 80, 500);
        detector.measure(round(chest, 520, 80, 520), 520, 80, 520);
        assertEquals(1, detector.possible().size());
        assertArrayEquals(chest, detector.possible().getFirst());
        detector.found();
        assertTrue(detector.possible().isEmpty());
    }

    private static double round(int[] chest, double x, double y, double z) {
        double d = Math.sqrt(Math.pow(chest[0] - x, 2) + Math.pow(chest[1] + 1 - y, 2) + Math.pow(chest[2] - z, 2));
        return Math.round(d * 10) / 10.0;
    }
}
