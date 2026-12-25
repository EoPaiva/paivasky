package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.Daily.Task;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class DailyTest {
    private static final long HOUR = 3_600_000;
    /** 15h em Brasília, 13h em Nova York. */
    private static final long NOW = Instant.parse("2026-12-24T18:00:00Z").toEpochMilli();
    private final Notebook book = new Notebook();

    private Task task(String id, long now) { return Daily.tasks(book, List.of("Regar"), now).stream().filter(t -> t.id().equals(id)).findFirst().orElseThrow(); }

    @Test
    void theDayTurnsAtMidnightInNewYork() {
        assertEquals(Instant.parse("2026-12-24T05:00:00Z").toEpochMilli(), Daily.start(NOW));
        assertEquals(Instant.parse("2026-07-01T04:00:00Z").toEpochMilli(), Daily.start(Instant.parse("2026-07-01T12:00:00Z").toEpochMilli()));
        assertEquals(Instant.parse("2026-12-23T05:00:00Z").toEpochMilli(), Daily.start(Instant.parse("2026-12-24T04:59:00Z").toEpochMilli()));
    }

    @Test
    void fetchurComesBackAtMidnight() {
        assertTrue(task("fetchur", NOW).ready());
        Daily.hear(book, "[NPC] Fetchur: thanks thats probably what i needed", NOW);
        assertFalse(task("fetchur", NOW + 10 * HOUR).ready());
        assertEquals(Instant.parse("2026-12-25T05:00:00Z").toEpochMilli(), task("fetchur", NOW).back());
        assertTrue(task("fetchur", NOW + 11 * HOUR).ready());
    }

    @Test
    void puzzlerAndExperimentsTakeADay() {
        Daily.hear(book, "Puzzler gave you 2,500 Mithril Powder for solving the puzzle!", NOW);
        Daily.hear(book, "You claimed the Superpairs rewards!", NOW);
        assertFalse(task("puzzler", NOW + 23 * HOUR).ready());
        assertTrue(task("puzzler", NOW + 24 * HOUR).ready());
        assertFalse(task("superpairs", NOW + 23 * HOUR).ready());
        assertTrue(task("chronomatron", NOW).ready());
    }

    @Test
    void fourCommissionsADay() {
        for (int i = 0; i < 3; i++) Daily.hear(book, "MITHRIL MINER Commission Complete! Visit the King to claim your rewards!", NOW);
        assertEquals(3, task("comissoes", NOW).done());
        Daily.hear(book, "MITHRIL MINER Commission Complete! Visit the King to claim your rewards!", NOW);
        assertFalse(task("comissoes", NOW).ready());
        assertEquals(0, task("comissoes", NOW + 12 * HOUR).done());
        Daily.hear(book, "MITHRIL MINER Commission Complete! Visit the King to claim your rewards!", NOW + 12 * HOUR);
        assertEquals(1, task("comissoes", NOW + 12 * HOUR).done());
    }

    @Test
    void otherPlayersDoNotCount() {
        Daily.hear(book, "Party > Bia: You claimed the Superpairs rewards!", NOW);
        Daily.hear(book, "Bia: MITHRIL MINER Commission Complete! Visit the King", NOW);
        assertTrue(Daily.tasks(book, List.of(), NOW).stream().allMatch(t -> t.done() == 0));
    }

    @Test
    void clicksMarkAndUnmark() {
        for (Task t : Daily.tasks(book, List.of("Regar"), NOW)) Daily.flip(book, t, NOW);
        assertTrue(Daily.tasks(book, List.of("Regar"), NOW).stream().noneMatch(Task::ready));
        for (Task t : Daily.tasks(book, List.of("Regar"), NOW)) Daily.flip(book, t, NOW);
        assertTrue(Daily.tasks(book, List.of("Regar"), NOW).stream().allMatch(Task::ready));
        assertTrue(task("meu.Regar", NOW).own());
    }

    @Test
    void whatIsLeftComesFirst() {
        Daily.hear(book, "[NPC] Fetchur: come back another time, maybe tmrw", NOW);
        assertEquals("fetchur", Daily.tasks(book, List.of(), NOW).getLast().id());
    }
}
