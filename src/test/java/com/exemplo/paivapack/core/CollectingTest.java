package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CollectingTest {
    private static final long MIN = 60_000;
    private final Notebook book = new Notebook();
    private final Collecting all = new Collecting(Map.of(
            "ENCHANTED_COBBLESTONE", List.of(new Recipes.Way('C', 1, List.of(new Recipes.Part("COBBLESTONE", 160)))),
            "SUPER", List.of(new Recipes.Way('C', 1, List.of(new Recipes.Part("ENCHANTED_COBBLESTONE", 512)))),
            "MIXED", List.of(new Recipes.Way('C', 1, List.of(new Recipes.Part("COBBLESTONE", 8), new Recipes.Part("STICK", 1))))));

    private void menu(String have) {
        assertTrue(Collecting.learn(book, "COBBLESTONE", List.of("View all your Cobblestone Collection progress!", "", "Progress to Cobblestone IX: 87.3%", "                          " + have + "/50k", "", "Click to view!")));
    }

    @Test
    void theMenuTeachesAndTheSacksCount() {
        menu("43,649");
        assertNull(all.now(book, 0)); // só mostra o que está sendo juntado
        all.sack(book, "COBBLESTONE", 351, 0);
        all.sack(book, "ENCHANTED_COBBLESTONE", 10, MIN);
        all.sack(book, "MIXED", 900, MIN);
        all.sack(book, "STICK", 900, MIN);
        Collecting.Now now = all.now(book, 2 * MIN);
        assertEquals(new Collecting.Now("COBBLESTONE", 9, 45_600, 50_000, 1951 * 30), now);
        assertEquals(4_400, now.left());
        assertEquals(Math.round(4_400 / (1951 * 30.0) * 3_600_000), now.time());
        all.sack(book, "SUPER", 1, 2 * MIN);
        assertEquals(0, all.now(book, 2 * MIN).left());
        assertNull(all.now(book, 5 * MIN)); // parou de juntar
    }

    @Test
    void takingOutAndPuttingBackIsNotProgress() {
        menu("1,000");
        all.sack(book, "COBBLESTONE", -640, 0);
        all.sack(book, "COBBLESTONE", 640, 1);
        assertNull(all.now(book, 1));
        all.sack(book, "ENCHANTED_COBBLESTONE", -1, 2);
        all.sack(book, "COBBLESTONE", 200, 3);
        assertEquals(1_040, all.now(book, 3).have());
    }

    @Test
    void aMaxedOneIsForgotten() {
        menu("43,649");
        assertFalse(Collecting.learn(book, "COBBLESTONE", List.of("Total Collected: 2,012,418", "", "Click to view!")));
        all.sack(book, "COBBLESTONE", 100, 0);
        assertNull(all.now(book, 0));
    }
}
