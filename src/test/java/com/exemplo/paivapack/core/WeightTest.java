package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class WeightTest {
    @Test void topSkillsGiveTheKnownPoints() {
        assertEquals(1750, Weight.skill("mining", 60, 111_672_425), 1);
        assertEquals(2200, Weight.skill("farming", 60, 111_672_425), 1);
        assertEquals(850, Weight.skill("foraging", 50, 55_172_425), 1);
        assertEquals(200, Weight.skill("alchemy", 50, 55_172_425), 1);
        assertTrue(Weight.skill("alchemy", 50, 80_000_000) > 200);
        assertEquals(0, Weight.skill("runecrafting", 25, 1e6)); // não conta no peso
        assertEquals(0, Weight.skill("mining", 0, 0));
    }

    @Test void slayersAndDungeons() {
        assertEquals(1_000_000 / 2208.0, Weight.slayer("zombie", 1_000_000), 0.01);
        assertTrue(Weight.slayer("zombie", 3_000_000) > Weight.slayer("zombie", 2_000_000));
        assertEquals(0, Weight.slayer("blaze", 5_000_000));
        assertEquals(9500, Weight.catacombs(50, 569_809_640), 1);
        assertEquals(200, Weight.playedClass(50, 569_809_640), 1);
        assertTrue(Weight.catacombs(50, 900_000_000) > 9500);
        assertEquals(0, Weight.catacombs(0, 0));
    }
}
