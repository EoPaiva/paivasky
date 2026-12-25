package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RunFileTest {
    private static RunLog.Loot loot(String floor, long when, double value, double cost, String... items) {
        RunLog.Loot l = new RunLog.Loot();
        l.chest = "Bedrock Chest";
        l.floor = floor;
        l.when = when;
        l.value = value;
        l.cost = cost;
        for (String i : items) l.items.add(new RunLog.Thing(i, "", 1));
        return l;
    }

    private static RunLog.Run run(String floor, long when) {
        RunLog.Run r = new RunLog.Run();
        r.floor = floor;
        r.when = when;
        r.time = 300_000;
        r.score = 301;
        return r;
    }

    @Test void writesASheet() {
        RunLog.Run r = run("M7", 0);
        r.chests.add(loot("M7", 0, 5_000_000, 1_000_000, "Necron's Handle", "=HYPERLINK(1)"));
        String[] lines = RunFile.sheet(List.of(r), ZoneOffset.UTC).split("\n");
        assertEquals(2, lines.length);
        assertTrue(lines[1].startsWith("1970-01-01 00:00;M7;5:00;300;301;S+;"), lines[1]);
        assertTrue(lines[1].endsWith(";\"Bedrock Chest\";1000000;4000000;\"Necron's Handle, =HYPERLINK(1)\""), lines[1]);
        r.chests.getFirst().items.removeFirst();
        assertTrue(RunFile.sheet(List.of(r), ZoneOffset.UTC).contains("\"'=HYPERLINK(1)\"")); // não vira fórmula
        for (String trick : new String[] {"=A1\r", "\t=A1", "  =A1", "\u2028=A1"}) {
            r.chests.getFirst().items.set(0, new RunLog.Thing(trick, "", 1));
            assertTrue(RunFile.sheet(List.of(r), ZoneOffset.UTC).contains(";\"'=A1\""), trick);
        }
    }

    @Test void bringsTheTrackerHistory() {
        List<RunLog.Run> runs = RunFile.tracker("{\"runCompletions\":[{\"runSessionId\":\"a\",\"floor\":\"M5\",\"completedAtEpochMillis\":1000000,\"runTimeMs\":240000,\"score\":302},"
                + "{\"runSessionId\":\"b\",\"floor\":\"UNKNOWN\",\"completedAtEpochMillis\":1000000,\"runTimeMs\":240000},{\"runSessionId\":\"c\",\"floor\":\"F7\",\"completedAtEpochMillis\":5,\"runTimeMs\":0}, 7],"
                + "\"runHistory\":[{\"runSessionId\":\"a\",\"chestTitle\":\"Bedrock\",\"timestampEpochMillis\":1000001,\"chestValueCoins\":900,\"chestProfitCoins\":400,\"lootEntries\":[{\"rawName\":\"Wither Essence\",\"itemId\":\"ESSENCE_WITHER\",\"quantity\":20}]},"
                + "{\"runSessionId\":\"z\",\"chestTitle\":\"Wood\"}]}");
        assertEquals(1, runs.size());
        RunLog.Run r = runs.getFirst();
        assertEquals(400, r.profit());
        assertEquals(500, r.chests.getFirst().cost);
        assertEquals("Wither Essence x20", r.chests.getFirst().items.getFirst().name());
        RunLog log = new RunLog();
        log.add(run("M5", 1_010_000));
        log.add(run("F7", 9_000_000));
        assertEquals(0, log.bring(runs)); // já estava aqui; só os baús entram
        assertEquals(400, log.runs().getFirst().profit());
        assertEquals(1, log.bring(List.of(run("M5", 5_000_000))));
        assertEquals(List.of("M5", "M5", "F7"), log.runs().stream().map(o -> o.floor).toList());
    }

    @Test void keepsChestsBetweenSessions(@TempDir Path folder) throws Exception {
        Path file = folder.resolve("a.json");
        RunLog log = new RunLog();
        RunLog.Run r = run("M7", 100);
        log.add(r);
        log.loot(r, loot("M7", 200, 10, 4, "A"));
        log.loot(null, loot("F7", 300, 5, 0, "B"));
        log.save(file);
        RunLog again = RunLog.load(file);
        assertEquals(6, again.runs().getFirst().profit());
        assertEquals(List.of("F7", "M7"), again.loot("", 0).stream().map(l -> l.floor).toList());
        assertEquals(1, again.loot("M7", 0).size());
        assertEquals(1, again.loot("", 250).size());
        Files.writeString(file, "{\"runs\":[{\"floor\":\"F7\",\"when\":1,\"time\":2,\"parts\":{},\"rooms\":[],\"falls\":[]}],\"loose\":[null,{\"chest\":\"x\"}]}"); // de antes dos baús
        assertTrue(RunLog.load(file).runs().getFirst().chests.isEmpty());
    }

    @Test void oldRunsLoseOnlyTheDetails() {
        RunLog log = new RunLog();
        for (int i = 0; i < 302; i++) {
            RunLog.Run r = run("F7", i * 1_000_000L);
            r.rooms.add(new RunLog.Visit("Admin-4", 1, 1, 1));
            r.chests.add(loot("F7", i, 1, 0));
            log.add(r);
        }
        assertEquals(302, log.runs().size());
        assertTrue(log.runs().get(0).rooms.isEmpty() && log.runs().get(1).rooms.isEmpty());
        assertFalse(log.runs().get(2).rooms.isEmpty());
        assertEquals(1, log.runs().get(0).chests.size());
    }
}
