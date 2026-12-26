package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DuoTest {
    private static RunLog.Run run(String floor, int seconds, int score, String... team) {
        RunLog.Run r = new RunLog.Run();
        r.floor = floor;
        r.time = seconds * 1000L;
        r.score = score;
        for (String name : team) {
            TeamRun.Part p = new TeamRun.Part();
            p.name = name;
            r.team.add(p);
        }
        return r;
    }

    private static List<RunLog.Run> times(int n, RunLog.Run r) { return java.util.Collections.nCopies(n, r); }

    @Test
    void comparesTheSameFloorWithAndWithout() {
        List<RunLog.Run> all = new ArrayList<>(times(3, run("M7", 300, 306, "Eu", "Ana", "Bia")));
        all.addAll(times(3, run("M7", 338, 300, "Eu", "Bia", "Caio")));
        Map<String, Duo> duos = Duo.all(all, "Eu");
        assertEquals(new Duo("Ana", 3, -38_000, 6), duos.get("Ana"));
        assertEquals("0:38 mais rápido", duos.get("Ana").timeText());
        assertEquals("+6", duos.get("Ana").scoreText());
        assertEquals("0:38 mais lento", duos.get("Caio").timeText());
        assertEquals(null, duos.get("Bia"), "nunca jogou sem ela: não há com o que comparar");
        assertEquals(null, duos.get("Eu"));
    }

    @Test
    void anEasyFloorDoesNotMakeSomeoneLookFaster() {
        List<RunLog.Run> all = new ArrayList<>(times(9, run("F1", 90, 300, "Eu", "Ana")));
        all.addAll(times(9, run("M7", 330, 300, "Eu", "Bia")));
        assertTrue(Duo.all(all, "Eu").isEmpty());
    }

    @Test
    void fewRunsAndOldRunsDoNotCount() {
        List<RunLog.Run> all = new ArrayList<>(times(2, run("M7", 200, 300, "Eu", "Ana")));
        all.addAll(times(5, run("M7", 330, 300, "Eu", "Bia")));
        all.addAll(times(9, run("M7", 100, 300, "Eu"))); // das antigas só fica o próprio jogador
        assertTrue(Duo.all(all, "Eu").isEmpty());
    }
}
