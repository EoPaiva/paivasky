package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.Contests.Forecast;
import com.exemplo.paivapack.core.Contests.Live;
import com.exemplo.paivapack.core.Contests.Pace;
import com.exemplo.paivapack.core.Contests.Result;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ContestsTest {
    private static Result one(int day, long gold, boolean wide) {
        Result r = new Result();
        r.date = "Spring " + day + "th, Year 494";
        r.crop = "Wheat";
        r.score = 5;
        r.wide = wide;
        r.cuts.put("GOLD", gold);
        return r;
    }

    /** J1 */
    @Test
    void theGoalIsAskedInPointsAndInFortune() {
        Forecast f = Contests.forecast(60_000, 7_000, 5, 100_000);
        assertEquals(95_000, f.projected());
        assertEquals(8_000, f.needed());
        assertEquals(5_000, f.missing());
        assertEquals(700, Contests.fortune(600, 7_000, f.needed()), 1e-6);
        assertEquals(200, Contests.fortune(600, 7_000, 3_000), 1e-6, "com menos já dava");
        assertTrue(Double.isNaN(Contests.fortune(-1, 7_000, 8_000)), "sem a Fortune, só a produção");
        assertTrue(Double.isNaN(Contests.fortune(600, 0, 8_000)));
    }

    /** J2 */
    @Test
    void anotherToolIsNotAHarvest() {
        Pace p = new Pace();
        for (int i = 0; i <= 40; i++) p.see("Wheat", 1000 + i * 100, i * 1000L);
        assertEquals(6_000, p.perMinute(40_000), 1);
        p.see("Cactus", 900_000, 41_000);
        assertTrue(Double.isNaN(p.perMinute(41_000)), "outra cultura, outra medida");
        for (int i = 0; i <= 40; i++) p.see("Cactus", 900_000, 41_000 + i * 1000L);
        assertEquals(0, p.perMinute(81_000));
    }

    /** J3 */
    @Test
    void threeCutsAreNotEnough() {
        List<Result> book = new ArrayList<>();
        for (int i = 1; i <= 3; i++) Contests.keep(book, one(i, 100_000 + i, false));
        assertFalse(Contests.cut(book, "Wheat", "GOLD", false).enough());
        assertEquals(3, Contests.cut(book, "Wheat", "GOLD", false).samples());
        Forecast over = Contests.forecast(60_000, 7_000, 0, 100_000);
        assertEquals(60_000, over.projected());
        assertEquals(0, over.needed(), "sem divisão por zero");
        assertTrue(Contests.keep(book, one(3, 120_000, false)), "o resultado provisório é corrigido");
        assertEquals(3, book.size());
        assertFalse(Contests.keep(book, one(3, 120_000, false)));
        for (int i = 4; i <= 30; i++) Contests.keep(book, one(i, 200_000, false));
        assertEquals(20, Contests.cut(book, "Wheat", "GOLD", false).samples(), "só os últimos");
        assertEquals(200_000, Contests.cut(book, "Wheat", "GOLD", false).low());
    }

    /** J4 */
    @Test
    void contestsWithOtherRulesStayApart() {
        List<Result> book = new ArrayList<>();
        for (int i = 1; i <= 6; i++) Contests.keep(book, one(i, 100_000, false));
        for (int i = 7; i <= 12; i++) Contests.keep(book, one(i, 60_000, true));
        assertEquals(100_000, Contests.cut(book, "Wheat", "GOLD", false).value());
        assertEquals(60_000, Contests.cut(book, "Wheat", "GOLD", true).value());
        assertEquals(0, Contests.cut(book, "Cactus", "GOLD", false).samples());
        Pace p = new Pace();
        for (int i = 0; i <= 60; i++) p.see("Wheat", i * 100 + (i >= 30 ? 20_000 : 0), i * 1000L);
        assertEquals(6_000, p.perMinute(60_000), 150, "a coleta de uma vez não vira ritmo");
    }

    @Test
    void theBoardIsRead() {
        List<String> tab = List.of("○ Cocoa Beans ◆ Top 5.4%", "○ Wheat", "○ Cactus");
        Live l = Contests.live(List.of("Garden", "Jacob's Contest", " ○ Cocoa Beans 15m14s", "  Collected 104,291"), tab);
        assertEquals(new Live("Cocoa Beans", 914_000, 104_291, "", 5.4), l);
        Live gold = Contests.live(List.of("Jacob's Contest", "☘ Wheat 4m", "GOLD with 60,000"), List.of());
        assertEquals(60_000, gold.score());
        assertEquals("GOLD", gold.bracket());
        assertEquals(-1, Contests.live(List.of("Jacob's Contest", "○ Wheat 4m", "www.hypixel.net"), List.of()).score());
        assertNull(Contests.live(List.of("Garden", "Purse: 1"), List.of()));
        assertEquals(List.of("Cocoa Beans", "Wheat", "Cactus"), Contests.crops(tab));
    }

    @Test
    void theMenuIsRead() {
        Result r = Contests.result("Spring 31st, Year 494", List.of("Wheat Contest", "", "Your score: 45,123 collected!", "You placed in the GOLD bracket!", "", "DIAMOND (Top 2%): 1,234,567", "GOLD (Top 10%): 40,000", "Contest boosted by Finnegan!"), 9);
        assertEquals("Wheat", r.crop);
        assertEquals(45_123, r.score);
        assertEquals("GOLD", r.bracket);
        assertEquals(Map.of("DIAMOND", 1_234_567L, "GOLD", 40_000L), r.cuts);
        assertTrue(r.wide);
        assertNull(Contests.result("Go Back", List.of("To Calendar"), 9));
    }
}
