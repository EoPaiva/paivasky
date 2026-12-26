package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TabInfoTest {
    private static final TabInfo TAB = TabInfo.parse(List.of("Players (12)", "[300] Ana", "Info", "Area: Dwarven Mines", " Server: mini12",
            "Commissions:", " Mithril Miner: 35.7%", "               Info", " Lava Springs Titanium: DONE", "", "Powders:", " Mithril: 1,234,567", " Gemstone: 89",
            " Glacite: 0", "Forges:", " 1) Refined Diamond: Ready!", " 2) Drill Motor: 3h 5m", " 3) EMPTY", " 4) LOCKED",
            "Frozen Corpses:", " Lapis: NOT LOOTED", " Umber: LOOTED", "Pet:", " [Lvl 87] Mole", " 12,345/100k XP (12.3%)"));

    @Test void readsTheArea() {
        assertEquals("Dwarven Mines", TAB.area());
        assertEquals("Catacombs", TabInfo.parse(List.of("Dungeon: Catacombs")).area());
        assertEquals("", TabInfo.parse(List.of()).area());
    }

    @Test void readsCommissions() {
        assertEquals(List.of(new TabInfo.Commission("Mithril Miner", 0.357), new TabInfo.Commission("Lava Springs Titanium", 1)), TAB.commissions());
        assertTrue(TAB.commissions().get(1).done());
    }

    @Test void readsPowderForgesAndCorpses() {
        assertEquals(Map.of("Mithril", 1_234_567L, "Gemstone", 89L, "Glacite", 0L), TAB.powder());
        assertEquals(List.of(new TabInfo.Forge("Refined Diamond", ""), new TabInfo.Forge("Drill Motor", "3h 5m")), TAB.forges());
        assertEquals(List.of(new TabInfo.Corpse("Lapis", false), new TabInfo.Corpse("Umber", true)), TAB.corpses());
        assertEquals(2, TabInfo.parse(List.of("Frozen Corpses:", " Lapis: LOOTED", " Lapis: NOT LOOTED")).corpses().size(), "dois do mesmo tipo são dois");
        assertEquals(1, TAB.emptyForges());
        assertEquals(-1, TabInfo.parse(List.of("Area: Hub")).emptyForges(), "fora das minas não se sabe");
    }

    @Test void readsThePetAndLooseValues() {
        assertEquals(List.of("[Lvl 87] Mole", "12,345/100k XP (12.3%)"), TAB.section("Pet"));
        TabInfo dungeon = TabInfo.parse(List.of("Dungeon: Catacombs", "Time: 05m 03s", " Crypts: 3", "Team Deaths: 1", " Secrets Found: 12",
                " Secrets Found: 85.2%"));
        assertEquals("3", dungeon.value("Crypts"));
        assertEquals("12", dungeon.value("Secrets Found"), "vale o primeiro");
        assertNull(dungeon.value("Puzzles"));
    }

    @Test void whereToGoForACommission() {
        assertArrayEquals(new int[] {60, 197, -15}, Commissions.place("Lava Springs Titanium"));
        assertArrayEquals(new int[] {0, 128, 150}, Commissions.place("Glacite Walker Slayer"));
        assertNull(Commissions.place("Mithril Miner"));
    }
}
