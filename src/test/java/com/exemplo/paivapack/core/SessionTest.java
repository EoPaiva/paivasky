package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class SessionTest {
    private static RunLog.Run run(String floor, long minute, long seconds, int deaths) {
        RunLog.Run r = new RunLog.Run();
        r.floor = floor;
        r.when = minute * 60_000;
        r.time = seconds * 1000;
        r.deaths = deaths;
        r.xp = 30_000;
        return r;
    }

    @Test
    void aLongPauseStartsAnotherSession() {
        List<RunLog.Run> all = List.of(run("F7", 0, 300, 0), run("F7", 90, 300, 0), run("F7", 100, 300, 0));
        assertEquals(all.subList(1, 3), Session.last(all));
        assertEquals(List.of(), Session.last(List.of()));
    }

    @Test
    void tellsTheSessionInOneLine() {
        assertEquals("3 dungeons em 1h 5min, média 4:20. Melhor: F7 em 5:00. 90k de XP, 2 mortes.",
                Session.story(List.of(run("F7", 5, 300, 1), run("F7", 35, 360, 1), run("F1", 65, 120, 0))));
    }
}
