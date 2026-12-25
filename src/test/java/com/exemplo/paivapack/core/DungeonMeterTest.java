package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.DungeonMeter.Goal;
import java.util.List;
import org.junit.jupiter.api.Test;

class DungeonMeterTest {
    @Test
    void readsTheChosenItem() {
        Goal goal = new Goal("M7", "Necron's Handle", 48_985, 75_000);
        assertEquals(goal, DungeonMeter.read("Catacombs (M7) RNG Meter", "Necron's Handle", List.of("Dungeon Score: 48,985/75,000", "", "SELECTED")));
        assertEquals(goal, DungeonMeter.read("Catacombs RNG Meter", "RNG Meter", List.of("Catacombs (M7)", "", "Selected Drop", "Necron's Handle", "48,985/75,000")));
        assertEquals("F7", DungeonMeter.read("Catacombs RNG Meter", "RNG Meter", List.of("Catacombs (Floor VII)", "Selected Drop: Implosion", "1/2")).floor());
        assertEquals("M3", DungeonMeter.read("Catacombs RNG Meter", "RNG Meter", List.of("Master Mode Catacombs (Floor III)", "Selected Drop: Implosion", "1/2")).floor());
    }

    @Test
    void nothingChosenIsNothing() {
        assertNull(DungeonMeter.read("Catacombs RNG Meter", "RNG Meter", List.of("Catacombs (F7)", "You don't have an RNG drop", "selected!")));
        assertNull(DungeonMeter.read("Catacombs (M7) RNG Meter", "Implosion", List.of("Dungeon Score: 48,985/75,000")));
        assertNull(DungeonMeter.read("Revenant Horror RNG Meter", "Beheaded Horror", List.of("Slayer XP: 20,625/7,917", "SELECTED")));
        assertNull(DungeonMeter.read("Catacombs (Entrance) RNG Meter", "X", List.of("1/2", "SELECTED")));
    }

    @Test
    void countsLikeTheGame() {
        assertEquals(305, DungeonMeter.earned(305));
        assertEquals(200, DungeonMeter.earned(285));
        assertEquals(0, DungeonMeter.earned(269));
        assertEquals(86, DungeonMeter.left(48_985, 75_000, 305));
        assertEquals(0, DungeonMeter.left(80, 75, 1));
        assertEquals(-1, DungeonMeter.left(1, 75, 0));
    }
}
