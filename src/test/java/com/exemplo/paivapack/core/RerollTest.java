package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class RerollTest {
    private final Notebook book = new Notebook();
    private final Reroll reroll = new Reroll();

    private void see(int from, int count, double profit) { for (int i = 0; i < count; i++) reroll.saw(book, "F7", "Bedrock Chest", "itens " + (from + i), profit); }

    @Test
    void comparesWithWhatTheChestUsuallyGives() {
        see(0, 9, 1_000_000);
        assertNull(Reroll.advice(book, "F7", "Bedrock", 0, 500_000), "ainda são poucos");
        see(9, 1, 21_000_000);
        Reroll.Advice advice = Reroll.advice(book, "F7", "Bedrock", 200_000, 500_000);
        assertEquals(3_000_000, advice.average());
        assertEquals(10, advice.seen());
        assertEquals(2_300_000, advice.gain());
        assertTrue(Reroll.advice(book, "F7", "Bedrock", 5_000_000, 500_000).gain() < 0, "um baú bom fica como está");
    }

    @Test
    void aBadChestCountsAsZeroBecauseItIsNotOpened() {
        see(0, 10, -800_000);
        assertEquals(0, Reroll.advice(book, "F7", "Bedrock", -800_000, 500_000).average());
        assertEquals(-500_000, Reroll.advice(book, "F7", "Bedrock", -800_000, 500_000).gain());
    }

    @Test
    void tellsTheStoryOfEachChest() {
        see(0, 3, 6_000_000);
        see(3, 1, -500_000);
        reroll.saw(book, "F7", "Obsidian Chest", "outro", 100_000);
        assertEquals(List.of(new Reroll.Story("Bedrock", 4, 4_500_000, 0.75, 6_000_000), new Reroll.Story("Obsidian", 1, 100_000, 1, 100_000)), Reroll.stories(book, "F7"));
        assertEquals(List.of("F7"), Reroll.floors(book));
        assertEquals(List.of(), Reroll.stories(book, "M7"));
        assertEquals(500_000, new Reroll.Advice(1_500_000, 10, 0).line(1_000_000));
        assertEquals(0, new Reroll.Advice(300_000, 10, 0).line(1_000_000));
    }

    @Test
    void theSameChestIsCountedOnce() {
        see(0, 1, 5);
        see(0, 1, 5);
        reroll.saw(book, null, "Bedrock", "x", 5);
        reroll.saw(book, "F7", "Obsidian", "itens 0", 5);
        assertEquals(1, Reroll.seen(book, "F7", "Bedrock"));
        assertEquals(1, Reroll.seen(book, "F7", "Obsidian"));
    }
}
