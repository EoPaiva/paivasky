package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.LuckBook.Look;
import com.exemplo.paivapack.core.LuckBook.Target;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LuckWatchTest {
    private static final String REV = "slayer/zombie/5";
    private final LuckBook book = new LuckBook();
    private final LuckWatch watch = new LuckWatch();
    private final Notebook notes = new Notebook();
    private Target heart;

    @BeforeEach
    void follow() { heart = book.follow("Warden Heart", 1); }

    private Look look() { return book.look(heart, 0, false); }

    private void miss(long at) {
        watch.boss(book, REV, "", false, at);
        watch.tick(book, at + LuckWatch.SETTLE + 1);
    }

    @Test
    void aBossIsOneTryAndItsDropsBelongToIt() {
        miss(10_000);
        assertEquals(1, look().now());
        watch.boss(book, REV, "", false, 60_000);
        watch.drop(book, "Warden Heart", 1, 60_100);
        watch.drop(book, "Scythe Blade", 1, 60_120);
        watch.tick(book, 64_000);
        watch.tick(book, 65_000);
        assertEquals(List.of(2, 1, 0), List.of(look().tries(), look().hits(), look().now()));
    }

    @Test
    void aLateDropReplacesTheMiss() {
        miss(10_000);
        watch.drop(book, "Warden Heart", 1, 19_000);
        assertEquals(List.of(1, 1, 0), List.of(look().tries(), look().hits(), look().now()));
        watch.drop(book, "Warden Heart", 1, 40_000);
        assertEquals(1, look().items(), "depois da janela o drop já não é deste boss");
    }

    @Test
    void aDropJustBeforeTheMessageStillCounts() {
        watch.drop(book, "Warden Heart", 1, 9_500);
        miss(10_000);
        assertEquals(1, look().hits());
        watch.drop(book, "Deep Sea Orb", 1, 30_000);
        miss(30_500);
        assertFalse(book.seen().contains("Deep Sea Orb"), "um drop de pesca não é do boss");
    }

    @Test
    void leavingAtOnceIsAGapNotAMiss() {
        miss(10_000);
        watch.boss(book, REV, "", false, 60_000);
        watch.leave(book, 60_400);
        assertEquals(List.of(1, 1, 0), List.of(look().tries(), look().gaps(), look().now()));
        miss(90_000);
        assertTrue(look().broken());
    }

    @Test
    void theMeterTellsAboutBossesTheModDidNotSee() {
        watch.boss(book, REV, "", false, 10_000);
        watch.meter(book, notes, 1000, 2500, 10_010);
        watch.tick(book, 14_000);
        watch.boss(book, REV, "", false, 60_000);
        watch.meter(book, notes, 2500, 4000, 60_010);
        watch.tick(book, 64_000);
        assertEquals(0, look().gaps());
        watch.boss(book, REV, "", false, 90_000);
        watch.meter(book, notes, 4000, 8500, 90_010);
        watch.tick(book, 94_000);
        assertEquals(List.of(3, 1, 1), List.of(look().tries(), look().gaps(), look().now()));
    }

    @Test
    void onlyAFullMeterMakesItGuaranteed() {
        watch.boss(book, REV, "Warden Heart", true, 10_000);
        watch.drop(book, "Warden Heart", 1, 10_100);
        watch.tick(book, 14_000);
        assertEquals(List.of(1, 1), List.of(look().hits(), look().sure()));
        assertEquals(0, book.look(heart, 0, true).tries());
        watch.boss(book, REV, "Warden Heart", false, 60_000);
        watch.drop(book, "Warden Heart", 1, 60_100);
        watch.tick(book, 64_000);
        assertEquals(1, look().sure());
    }

    @Test
    void theMeterGoingBackWithoutTheDropIsAGap() {
        miss(10_000);
        watch.boss(book, REV, "Warden Heart", true, 60_000);
        watch.meter(book, notes, 9000, 1500, 60_010);
        watch.tick(book, 64_000);
        assertEquals(1, look().gaps());
    }

    // ---- baús

    private static ChestMemory.Run run(ChestMemory memory, long at) { return memory.finished("F7", at); }

    private static ChestMemory.Seen chest(String name, String... items) {
        ChestMemory.Seen s = new ChestMemory.Seen();
        s.chest = name;
        for (String i : items) s.parts.add(new ChestMemory.Part(i, "X", 1));
        return s;
    }

    @Test
    void lookingAgainOrBuyingIsNotAnotherDraw() {
        ChestMemory memory = new ChestMemory();
        Target handle = book.follow("Necron's Handle", 1);
        ChestMemory.Run r = run(memory, 1_000_000);
        List<ChestMemory.Seen> all = List.of(chest("Bedrock Chest", "Wither Blood"), chest("Wood Chest", "Wither Blood"));
        LuckWatch.chests(book, r, all, 5);
        LuckWatch.chests(book, r, all, 6);
        assertEquals(1, book.look(handle, 0, false).tries());
        memory.rolled(r, "Bedrock Chest");
        LuckWatch.chests(book, r, all, 7);
        assertEquals(2, book.look(handle, 0, false).now(), "a Kismet confirmada é outra chance, mesmo com os mesmos itens");
        LuckWatch.chests(book, run(memory, 9_000_000), List.of(chest("Bedrock Chest", "Shiny Necron's Handle")), 8);
        assertEquals(1, book.look(handle, 0, false).hits());
    }

    @Test
    void aRunNobodyLookedAtIsAGap() {
        ChestMemory memory = new ChestMemory();
        Target handle = book.follow("Necron's Handle", 1);
        ChestMemory.Run seen = run(memory, 1_000_000);
        memory.learn(seen, List.of(chest("Bedrock Chest", "Wither Blood")), true);
        LuckWatch.chests(book, seen, seen.chests, 5);
        ChestMemory.Run wood = run(memory, 5_000_000);
        memory.learn(wood, List.of(chest("Wood Chest", "Wither Blood")), false);
        memory.expire(1_000_000 + ChestMemory.KEPT + 100_000);
        for (ChestMemory.Run r : memory.gone()) LuckWatch.gone(book, r);
        assertEquals(0, book.look(handle, 0, false).gaps(), "todos os baús dela foram vistos");
        memory.expire(Long.MAX_VALUE);
        for (ChestMemory.Run r : memory.gone()) LuckWatch.gone(book, r);
        assertEquals(1, book.look(handle, 0, false).gaps());
        assertTrue(memory.gone().isEmpty());
    }
}
