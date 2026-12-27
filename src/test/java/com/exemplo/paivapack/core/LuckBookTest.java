package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.LuckBook.Look;
import com.exemplo.paivapack.core.LuckBook.Target;
import com.exemplo.paivapack.core.LuckBook.Try;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LuckBookTest {
    private static final String BED = "chest/F7/Bedrock";
    private static final String HANDLE = "Necron's Handle";
    private static final Map<String, Integer> NONE = Map.of("Wither Blood", 1);
    @TempDir Path dir;

    private static LuckBook dry(int n) {
        LuckBook b = new LuckBook();
        for (int i = 0; i < n; i++) b.add(BED, 1000 + i, NONE);
        return b;
    }

    @Test
    void theRulesSayWhereEachItemComesFrom() {
        assertEquals(java.util.Set.of(BED, "chest/M7/Bedrock"), LuckRules.of(HANDLE).keySet());
        assertEquals(0.001067, LuckRules.of(HANDLE).get(BED).low(), 1e-12);
        assertEquals(0.001176, LuckRules.of(HANDLE).get(BED).high(), 1e-12);
        assertEquals(0.0002, LuckRules.of("Warden Heart").get("slayer/zombie/5").low(), 1e-15);
        assertEquals("slayer/zombie/5", LuckRules.slayer("Revenant Horror V"));
        assertEquals("slayer/vampire/3", LuckRules.slayer("Bloodfiend III"));
        assertNull(LuckRules.slayer("Bal I"));
        assertEquals(BED, LuckRules.chest("F7", "Bedrock Chest"));
        for (String item : LuckRules.items()) for (var c : LuckRules.of(item).values()) assertTrue(c.low() > 0 && c.low() <= c.high() && c.high() < 0.1, item);
        assertTrue(LuckRules.items().stream().allMatch(i -> DropList.find(i, "") != null), "todo item com chance está na lista de drops");
    }

    @Test
    void onlyTheRightChestIsATry() {
        LuckBook b = dry(3);
        b.add("chest/F7/Wood", 2000, NONE);
        b.add("chest/F6/Bedrock", 2001, NONE);
        Target t = b.follow(HANDLE, 1);
        assertEquals(3, b.look(t, 0, false).now());
        b.add(BED, 2002, Map.of(HANDLE, 1));
        Look l = b.look(t, 0, false);
        assertEquals(List.of(4, 1, 0, 3), List.of(l.tries(), l.hits(), l.now(), l.best()));
        assertEquals(3, l.streaks().getFirst().misses());
    }

    @Test
    void aLateDropFixesTheStreak() {
        LuckBook b = new LuckBook();
        Target t = b.follow("Warden Heart", 1);
        b.add("slayer/zombie/5", 10, Map.of());
        Try second = b.add("slayer/zombie/5", 20, Map.of());
        assertEquals(2, b.look(t, 0, false).now());
        b.late(second, "Warden Heart", 1, false);
        assertEquals(0, b.look(t, 0, false).now());
        assertEquals(2, b.look(t, 0, false).tries());
    }

    @Test
    void aStackIsOneHit() {
        LuckBook b = new LuckBook();
        Target t = b.follow("Scorched Books", 1);
        b.add("slayer/blaze/4", 10, Map.of("Scorched Books", 5));
        Look l = b.look(t, 0, false);
        assertEquals(1, l.hits());
        assertEquals(5, l.items());
    }

    @Test
    void aGapBreaksTheStreakWithoutInventingMisses() {
        LuckBook b = dry(5);
        Target t = b.follow(HANDLE, 1);
        b.gap(BED, 3000);
        b.gap(BED, 3001);
        b.add(BED, 3002, NONE);
        Look l = b.look(t, 0, false);
        assertEquals(List.of(6, 1, 5, 1), List.of(l.tries(), l.now(), l.best(), l.gaps()));
        assertTrue(l.broken());
        b.gap("slayer/zombie/5", 3003);
        assertEquals(1, b.look(t, 0, false).now(), "a lacuna de outra origem não mexe aqui");
        b.add(BED, 3004, Map.of(HANDLE, 1));
        b.add(BED, 3005, NONE);
        assertFalse(b.look(t, 0, false).broken(), "depois de um acerto a seca é certa de novo");
    }

    @Test
    void aGuaranteedDropEndsTheDroughtButIsNotLuck() {
        LuckBook b = dry(9);
        Target t = b.follow(HANDLE, 1);
        Try given = b.add(BED, 5000, Map.of());
        b.late(given, HANDLE, 1, true);
        b.add(BED, 5001, NONE);
        Look all = b.look(t, 0, false);
        assertEquals(List.of(11, 1, 1, 1), List.of(all.tries(), all.hits(), all.sure(), all.now()));
        assertTrue(all.streaks().getFirst().sure());
        Look natural = b.look(t, 0, true);
        assertEquals(List.of(10, 0), List.of(natural.tries(), natural.hits()));
        b.sure(given.id, HANDLE, false);
        assertEquals(1, b.look(t, 0, true).hits());
    }

    @Test
    void pausingAndRestartingKeepTheOldOnes() {
        LuckBook b = dry(4);
        Target t = b.follow(HANDLE, 1);
        b.pause(t, 2000);
        b.add(BED, 2500, NONE);
        b.pause(t, 3000);
        b.add(BED, 3500, NONE);
        Look l = b.look(t, 0, false);
        assertEquals(List.of(5, 1, 4), List.of(l.tries(), l.now(), l.best()));
        assertTrue(l.broken());
        t.restarts.add(3600L);
        assertEquals(0, b.look(t, 0, false).tries());
        assertEquals(6, b.tries().size());
    }

    @Test
    void theChanceUsesHowManyOfEach() {
        LuckRules.Chance c = LuckBook.some(HANDLE, Map.of(BED, 100, "chest/M7/Bedrock", 50));
        assertEquals(1 - Math.pow(1 - 0.001067, 100) * Math.pow(1 - 0.001296, 50), c.low(), 1e-12);
        assertTrue(c.high() > c.low());
        assertNull(LuckBook.some(HANDLE, Map.of("chest/F7/Obsidian", 1)), "sem a chance publicada não há conta");
        assertEquals(0, LuckBook.some(HANDLE, Map.of()).low(), 0);
    }

    @Test
    void aRestartAndATornLineLoseNothingElse() throws IOException {
        Path log = dir.resolve("a/sorte.txt");
        Path targets = dir.resolve("a/alvos.json");
        LuckBook b = dry(3);
        b.follow(HANDLE, 7);
        String[] out = b.pending();
        LuckBook.append(log, out[0]);
        SafeFile.write(targets, out[1]);
        assertEquals("", b.pending()[0]);
        assertNull(b.pending()[1]);
        b.late(b.get(3), HANDLE, 1, false);
        LuckBook.append(log, b.pending()[0]);
        Files.writeString(log, Files.readString(log) + "4\t99\tchest/F7/Bed");
        LuckBook again = LuckBook.load(log, targets);
        assertEquals(3, again.tries().size());
        assertEquals(1, again.look(again.target(HANDLE), 0, false).hits());
        again.add(BED, 100, NONE);
        LuckBook.append(log, again.pending()[0]);
        assertEquals(4, LuckBook.load(log, targets).tries().size(), "a linha cortada não estraga a seguinte");
    }

    @Test
    void theSameGapIsWrittenOnce() {
        LuckBook b = dry(2);
        b.gap(BED, 3000);
        b.gap(BED, 3001);
        assertEquals(3, b.tries().size());
    }

    @Test
    void aPausedTargetStopsCounting() {
        LuckBook b = dry(3);
        Target t = b.follow(HANDLE, 1);
        t.paused = 1002;
        assertEquals(2, b.look(t, 0, false).tries());
    }
}
