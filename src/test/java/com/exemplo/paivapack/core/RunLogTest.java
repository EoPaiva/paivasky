package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RunLogTest {
    private final RunLog log = new RunLog();

    private RunLog.Run run(String floor, long when, long blood, long end) {
        RunLog.Run r = new RunLog.Run();
        r.floor = floor;
        r.when = when;
        r.time = blood + end;
        r.parts.put("blood", blood);
        r.parts.put("end", end);
        log.add(r);
        return r;
    }

    @Test
    void aFloorOnlyLostHasNoRecord() {
        RunLog log = new RunLog();
        RunLog.Run lost = run("F7", 1000, 10_000, 60_000);
        lost.lost = true;
        log.add(lost);
        assertEquals(0, log.record("F7"));
        RunLog.Run won = run("F7", 2000, 20_000, 90_000);
        log.add(won);
        assertEquals(won.time, log.record("F7"));
    }

    @Test
    void comparesWithTheBestOfTheSameFloor() {
        run("F7", 0, 60_000, 300_000);
        RunLog.Run best = run("F7", 1, 70_000, 200_000);
        run("M7", 2, 1000, 1000);
        RunLog.Run now = run("F7", 3, 50_000, 230_000);
        assertEquals(best, log.best("F7", now));
        assertEquals(List.of(new RunLog.Lap("blood", 50_000, 70_000), new RunLog.Lap("end", 230_000, 200_000)), RunLog.laps(now, best));
        assertEquals(30_000, RunLog.laps(now, best).getLast().lost());
        assertEquals(0, RunLog.laps(now, null).getLast().lost());
        assertEquals(List.of("F7", "M7"), log.floors());
        assertNull(log.best("F1", null));
    }

    @Test
    void paceOnlyLosesTimeWhenAPartRunsLong() {
        RunLog.Run best = run("F7", 0, 60_000, 200_000);
        DungeonRun.Split blood = new DungeonRun.Split("blood", "", 50_000, -1, false);
        assertEquals(new RunLog.Pace(-10_000, 250_000), RunLog.pace(best, List.of(blood, new DungeonRun.Split("end", "", 100_000, -1, true))));
        assertEquals(new RunLog.Pace(5000, 265_000), RunLog.pace(best, List.of(blood, new DungeonRun.Split("end", "", 215_000, -1, true))));
        assertNull(RunLog.pace(best, List.of(new DungeonRun.Split("maxor", "", 5, -1, true))));
        assertNull(RunLog.pace(null, List.of(blood)));
    }

    @Test
    void cycleCountsTheWaitButNotTheBreaks() {
        run("F7", 0, 1, 299_999);
        assertEquals(300_000, log.cycle("F7"), "uma só: vale a duração");
        run("F7", 400_000, 1, 299_999);
        run("F7", 1_000_000, 1, 299_999);
        run("F7", 90_000_000, 1, 299_999); // parou de jogar
        assertEquals(500_000, log.cycle("F7"));
        assertEquals(0, log.cycle("M3"));
    }

    @Test
    void knowsWhatIsMissingFromTheInventory() {
        Map<String, Integer> usual = Map.of("HYPERION", 1, "SPIRIT_LEAP", 16, "ENDER_PEARL", 16);
        for (int i = 0; i < 3; i++) log.kit(usual);
        assertTrue(log.forgotten(Map.of()).isEmpty(), "com poucas corridas não dá para saber");
        log.kit(Map.of("HYPERION", 1, "SPIRIT_LEAP", 12, "ENDER_PEARL", 16, "ASPECT_OF_THE_VOID", 1));
        assertEquals(Map.of("SPIRIT_LEAP", 12, "ENDER_PEARL", 16), log.forgotten(Map.of("HYPERION", 1, "ENDER_PEARL", 3)));
        assertTrue(log.forgotten(Map.of("HYPERION", 1, "SPIRIT_LEAP", 5, "ENDER_PEARL", 5)).isEmpty());
        for (int i = 0; i < 4; i++) log.kit(Map.of("A", 1, "B", 1, "C", 1, "D", 1));
        assertTrue(log.forgotten(Map.of()).isEmpty(), "outro conjunto inteiro não é esquecimento");
    }

    @Test
    void killersAreCounted() {
        RunLog.Run r = run("F7", 0, 1, 1);
        r.falls.addAll(List.of(new RunLog.Fall("Eu", "Lost Adventurer", 5), new RunLog.Fall("Ana", "Bat", 6), new RunLog.Fall("Eu", "", 7), new RunLog.Fall("Eu", "Lost Adventurer", 8)));
        assertEquals(List.of(Map.entry("Lost Adventurer", 2)), log.killers("F7", "Eu"));
    }

    private static TeamRun.Part part(String name, int secrets, int rooms) {
        TeamRun.Part p = new TeamRun.Part();
        p.name = name;
        p.secrets = secrets;
        p.alone = rooms;
        return p;
    }

    @Test
    void tellsWhatThePlayerDid() {
        RunLog.Run r = run("F7", 0, 1, 1);
        r.secrets = 92;
        assertEquals("92% dos secrets do time", r.about("Eu"));
        r.team.add(part("Ana", 3, 9));
        r.team.add(part("Eu", 12, 1));
        r.deaths = 2;
        assertEquals("12 secrets, 1 sala, 2 mortes do grupo", r.about("Eu"));
        r.of("Eu").guess = true;
        assertEquals("~12 secrets, 1 sala, 2 mortes do grupo", r.about("Eu"));
        assertEquals(12, RunLog.secrets(List.of(r, run("F7", 5, 1, 1)), "Eu"));
        assertEquals(-1, RunLog.secrets(List.of(r), "Beto"));
    }

    @Test
    void goodDropsComeFirstAndCheapOnesDoNot() {
        RunLog.Run r = run("M7", 0, 1, 1);
        assertTrue(r.good().isEmpty());
        for (int i = 0; i < 2; i++) r.chests.add(new RunLog.Loot());
        r.chests.get(0).items.add(new RunLog.Thing("Wither Essence x100", "ESSENCE_WITHER", 300_000));
        r.chests.get(0).items.add(new RunLog.Thing("Recombobulator 3000", "RECOMBOBULATOR_3000", 7_000_000));
        r.chests.get(1).items.add(new RunLog.Thing("Necron's Handle", "NECRON_HANDLE", 420_000_000));
        assertEquals(List.of("NECRON_HANDLE", "RECOMBOBULATOR_3000"), r.good().stream().map(RunLog.Thing::key).toList());
    }

    @Test
    void oldRunsKeepOnlyWhatThePlayerDid() {
        log.me("Eu");
        RunLog.Run old = run("F7", 0, 1, 1);
        old.team.add(part("Ana", 3, 9));
        old.team.add(part("Eu", 12, 1));
        for (int i = 1; i <= 300; i++) run("F7", i, 1, 1);
        assertEquals(List.of("Eu"), old.team.stream().map(p -> p.name).toList());
    }

    @Test
    void savesAndSurvivesABadFile(@TempDir Path folder) throws Exception {
        RunLog.Run r = run("F7", 5, 60_000, 200_000);
        r.rooms.add(new RunLog.Visit("Market-5", 30_000, 4, 5));
        log.kit(Map.of("HYPERION", 1));
        Path file = folder.resolve("a.json");
        log.save(file);
        RunLog back = RunLog.load(file);
        assertEquals(r.parts, back.last().parts);
        assertEquals(r.rooms, back.last().rooms);
        Files.writeString(file, "{\"runs\":[null,{\"floor\":null},{\"time\":-1}],\"kits\":null}");
        assertTrue(RunLog.load(file).runs().isEmpty());
        assertTrue(RunLog.load(folder.resolve("nada.json")).runs().isEmpty());
    }

    @Test
    void readsTheEndOfTheDungeon() {
        assertEquals(new RunLog.Fall("Eu", "Shadow Assassin", 9), DungeonText.fall(" ☠ You were killed by Shadow Assassin and became a ghost.", "Eu", 9));
        assertEquals(new RunLog.Fall("Ana", "", 9), DungeonText.fall(" ☠ Ana fell into the void and became a ghost.", "Eu", 9));
        assertNull(DungeonText.fall("      ☠ Defeated Sadan in 05m 01s", "Eu", 9));
        assertNull(DungeonText.fall("Party > Ana: became a ghost", "Eu", 9));
        assertEquals(28_000.5, DungeonText.xp("       +28,000.5 Catacombs Experience"));
        assertEquals(0, DungeonText.xp("+10,000 Mage Experience"));
    }

    @Test
    void levels() {
        assertEquals(569_809_640, CataLevel.total(50));
        assertEquals(0, CataLevel.of(0));
        assertEquals(1.5, CataLevel.of(50 + 37.5));
        assertEquals(50.5, CataLevel.of(569_809_640 + 100_000_000.0), 1e-9);
    }

    @Test
    void noticesClothesNeverWornInADungeon() {
        List<String> mage = List.of("STORM_CHESTPLATE", "PET-Sheep");
        for (int i = 0; i < 3; i++) log.wore(mage);
        assertEquals(List.of(), log.strange(List.of("DIVAN_CHESTPLATE")), "poucas corridas para dizer");
        log.wore(List.of("NECRON_CHESTPLATE", "PET-Golden Dragon"));
        assertEquals(List.of("DIVAN_CHESTPLATE"), log.strange(List.of("DIVAN_CHESTPLATE", "PET-Sheep")));
        assertEquals(List.of(), log.strange(List.of("NECRON_CHESTPLATE", "PET-Sheep")), "trocar de classe não é engano");
        for (int i = 0; i < 12; i++) log.wore(mage);
        assertEquals(List.of("NECRON_CHESTPLATE"), log.strange(List.of("NECRON_CHESTPLATE")), "roupa antiga é esquecida");
    }
}
