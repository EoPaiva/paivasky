package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DungeonRunTest {
    private static final String START = "[NPC] Mort: Here, I found this map when I first entered the dungeon.";
    private final Map<String, Long> bests = new HashMap<>();
    private final DungeonRun run = new DungeonRun();

    private void begin(String floor) {
        run.read(TabInfo.EMPTY, List.of(" ⏣ The Catacombs (" + floor + ")"), 0, 0);
        run.message(START, 1000, bests);
    }

    @Test
    void splitsAndRecords() {
        begin("F7");
        assertTrue(run.running());
        assertEquals("blood", run.phase());
        assertTrue(run.message("[BOSS] The Watcher: Things feel a little more roomy now, eh?", 31_000, bests));
        run.message("[BOSS] The Watcher: Let's see how you can handle this.", 40_000, bests);
        assertEquals("watcher", run.phase());
        run.message("[BOSS] The Watcher: You have proven yourself. You may pass.", 91_000, bests);
        assertFalse(run.inBoss());
        run.message("[BOSS] Maxor: WELL! WELL! WELL! LOOK WHO'S HERE!", 200_000, bests);
        assertTrue(run.inBoss());
        assertEquals("maxor", run.phase());
        assertEquals(Map.of("F7:blood", 30_000L, "F7:watcher", 60_000L, "F7:portal", 109_000L), bests);
        DungeonRun.Split now = run.splits(210_000, bests).get(3);
        assertTrue(now.now());
        assertEquals(10_000, now.took());
        run.message("                     ☠ Defeated Maxor, Storm, Goldor, and Necron in 05m 01s", 500_000, bests);
        assertTrue(run.ended());
        assertEquals(499_000, run.time(900_000));
        assertFalse(bests.containsKey("F7:end"), "pulou partes: o tempo não vale como recorde");
    }

    /** Em 25/12/2026 o "Mimic morto" foi para a party na entrada da dungeon seguinte. */
    /** O Blood rusher descansa quando ela abre, e a próxima dungeon começa com ela fechada. */
    @Test
    void theBloodDoorIsForgottenInTheNextDungeon() {
        DungeonRun run = new DungeonRun();
        assertFalse(run.bloodOpen());
        run.message("The BLOOD DOOR has been opened!", 5, new HashMap<>());
        assertTrue(run.bloodOpen(), "quem entrou no meio também vê");
        run.leave();
        assertFalse(run.bloodOpen(), "saiu da dungeon");
        run.message("The BLOOD DOOR has been opened!", 5, new HashMap<>());
        run.message(START, 10, new HashMap<>());
        assertFalse(run.bloodOpen(), "começou outra");
        run.message("Party > Ana: The BLOOD DOOR has been opened!", 20, new HashMap<>());
        assertFalse(run.bloodOpen(), "alguém escreveu no chat");
    }

    @Test
    void theNextDungeonHasItsOwnMimic() {
        begin("F6");
        run.message("Party > [MVP+] Ana: Mimic dead!", 2000, bests);
        assertTrue(run.mimic());
        run.leave();
        assertFalse(run.mimic(), "ficou o Mimic da corrida passada");
    }

    @Test
    void aFriendWithTheModInPortugueseTellsAboutTheMimic() {
        begin("F6");
        run.message("Party > [MVP+] Ana: Mimic vivo", 2000, bests);
        assertFalse(run.mimic());
        run.message("Party > [MVP+] Ana: Mimic morto", 3000, bests);
        assertTrue(run.mimic());
    }

    @Test
    void aSlowerRunKeepsTheRecord() {
        bests.put("F1:blood", 5000L);
        begin("F1");
        assertFalse(run.message("[BOSS] The Watcher: You'll do.", 21_000, bests));
        assertEquals(5000, bests.get("F1:blood"));
        assertEquals(20_000, run.splits(30_000, bests).getFirst().took());
    }

    @Test
    void perfectScore() {
        begin("F7");
        run.message("[BOSS] The Watcher: You have proven yourself. You may pass.", 60_000, bests);
        run.message("[BOSS] Maxor: WELL! WELL! WELL!", 100_000, bests);
        TabInfo tab = TabInfo.parse(List.of(" Completed Rooms: 36", " Secrets Found: 100.0%", " Crypts: 7", " Quiz: [✔]"));
        run.read(tab, List.of("The Catacombs (F7)", "Cleared: 100% (300)"), 0, 120_000);
        assertEquals(307, run.score());
        assertEquals("S+", DungeonRun.grade(run.score()));
        run.ezpz(true);
        run.read(tab, List.of("The Catacombs (F7)", "Cleared: 100% (300)"), 0, 120_000);
        assertEquals(317, run.score());
    }

    @Test
    void planCountsTheRoomsStillToClear() {
        begin("F7");
        TabInfo tab = TabInfo.parse(List.of(" Completed Rooms: 9", " Secrets Found: 10", " Secrets Found: 20.0%", " Crypts: 2", " Quiz: [✦]", " Boulder: [✖]"));
        run.read(tab, List.of("The Catacombs (F7)", "Cleared: 25% (90)"), 0, 60_000);
        // 90 de habilidade, 60 das salas, 100 do tempo e 2 de criptas: 252. Com o Mimic e 3 criptas, 257; não há 43 pontos de secrets
        assertEquals(270, run.plan().goal());
        assertEquals("7 secrets, 3 criptas, Mimic", run.plan().text());
        assertEquals(840_000 - 59_000, run.spare(60_000));
        assertEquals("Terminais", DungeonRun.partName("F7", "terminals"));
        run.message("  ☠ Defeated Necron in 05m 01s", 500_000, bests);
        assertNull(run.plan());
    }

    @Test
    void lossesCount() {
        begin("F1");
        run.message(" ☠ Ana was killed by Zombie Knight and became a ghost.", 5000, bests);
        assertEquals(1, run.deaths());
        TabInfo tab = TabInfo.parse(List.of(" Completed Rooms: 18", " Secrets Found: 15%", " Crypts: 1", " Quiz: [✦]", " Boulder: [✖]"));
        run.read(tab, List.of("The Catacombs (F1)", "Cleared: 100%"), 0, 10_000);
        // habilidade 20+80-20-2, exploração 60+20, tempo 100, bônus 1
        assertEquals(78 + 80 + 100 + 1, run.score());
    }

    @Test
    void timeScore() {
        assertEquals(100, DungeonRun.speed(600, 600));
        assertEquals(95, DungeonRun.speed(660, 600));
        assertEquals(88, DungeonRun.speed(768, 600));
        assertTrue(DungeonRun.speed(9000, 600) >= 0);
    }
}
