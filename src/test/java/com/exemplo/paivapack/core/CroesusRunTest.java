package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class CroesusRunTest {
    private static final long NOW = 1_800_000_000_000L;
    private static final long MINUTE = 60_000;

    private static RunLog.Run run(String floor, long when, int score) {
        RunLog.Run r = new RunLog.Run();
        r.floor = floor;
        r.when = when;
        r.score = score;
        r.time = 300_000;
        return r;
    }

    /** As linhas são as que o Dungeon Run Tracker gravou do menu. */
    @Test void readsARun() {
        CroesusRun c = CroesusRun.read("Master Mode Catacombs - Floor VII", List.of("Players:", "Wzxh: Tank (50)", "Score: 302 (S+)", "Completed: 4 minutes ago", "", "No chests opened yet!"), NOW);
        assertEquals("M7", c.floor());
        assertEquals(302, c.score());
        assertTrue(c.unopened());
        assertTrue(c.from() < NOW - 5 * MINUTE + 1 && c.to() > NOW - 4 * MINUTE - 1);
        assertEquals("F5", CroesusRun.read("The Catacombs", List.of("Floor V"), NOW).floor());
        assertEquals("K1", CroesusRun.read("Kuudra - Basic Tier", List.of("Players:", "KanKraft: Routeless", "Completed: 15 secs ago"), NOW).floor());
        assertEquals("K5", CroesusRun.read("Kuudra's Hollow", List.of("Infernal Tier"), NOW).floor());
        assertNull(CroesusRun.read("Close", List.of(), NOW));
        assertNull(CroesusRun.read("Fishing Rod", List.of("Hot Tier"), NOW));
    }

    @Test void findsItInTheHistory() {
        RunLog.Run old = run("M7", NOW - 40 * MINUTE, 302);
        RunLog.Run right = run("M7", NOW - 4 * MINUTE - 20_000, 302);
        RunLog.Run other = run("F7", NOW - 4 * MINUTE, 302);
        List<RunLog.Run> all = List.of(old, right, other);
        assertSame(right, new CroesusRun("M7", 302, NOW - 6 * MINUTE, NOW - 3 * MINUTE, true).find(all));
        assertNull(new CroesusRun("M7", 300, NOW - 6 * MINUTE, NOW - 3 * MINUTE, true).find(all));
        assertNull(new CroesusRun("M7", 302, 0, 0, true).find(all)); // sem a hora não se adivinha
    }

    @Test void anOpenedRunIsNotTheOneStillClosed() {
        RunLog.Run first = run("M7", NOW - 50 * MINUTE, 302);
        RunLog.Run second = run("M7", NOW - 40 * MINUTE, 302);
        second.chests.add(new RunLog.Loot());
        assertSame(first, new CroesusRun("M7", 302, NOW - 60 * MINUTE, NOW, true).find(List.of(first, second)));
        assertSame(second, new CroesusRun("M7", 302, NOW - 60 * MINUTE, NOW, false).find(List.of(first, second)));
    }

    @Test void theKuudraKeyHasACost() {
        Prices p = Prices.parse("{\"products\":{\"ENCHANTED_RED_SAND\":{\"quick_status\":{\"sellPrice\":900,\"buyPrice\":1000}},\"ENCHANTED_MYCELIUM\":{\"quick_status\":{\"sellPrice\":500,\"buyPrice\":600}},"
                + "\"CORRUPTED_NETHER_STAR\":{\"quick_status\":{\"sellPrice\":90000,\"buyPrice\":100000}}}}", "{}");
        assertEquals(3_000_000 + 80 * 600 + 200_000, KuudraKey.cost("K5", p));
        assertEquals(0, KuudraKey.cost("F7", p));
        assertTrue(KuudraKey.needed("Paid Chest", List.of()));
        assertFalse(KuudraKey.needed("Free Chest", List.of("Cost", "FREE")));
    }
}
