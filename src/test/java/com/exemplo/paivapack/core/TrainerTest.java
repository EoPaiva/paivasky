package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class TrainerTest {
    private final List<RunLog.Run> runs = new ArrayList<>();

    private RunLog.Run run(long blood, long boss, long rest) {
        RunLog.Run r = new RunLog.Run();
        r.floor = "F7";
        r.when = runs.size();
        r.time = blood + boss + rest;
        r.parts.put("blood", blood);
        r.parts.put("maxor", boss);
        runs.add(r);
        return r;
    }

    @Test
    void needsAFewRuns() {
        run(60_000, 60_000, 0);
        run(60_000, 60_000, 0);
        assertNull(Trainer.read(runs, "Paiva"));
    }

    @Test
    void theUsualTimeIgnoresOneBadRunAndTheWorstPartComesFirst() {
        run(60_000, 100_000, 5_000);
        run(62_000, 90_000, 5_000);
        run(500_000, 130_000, 5_000);
        Trainer.Report r = Trainer.read(runs, "Paiva");
        assertEquals(3, r.runs());
        assertEquals(List.of(new Trainer.Part("maxor", 100_000, 90_000), new Trainer.Part("blood", 62_000, 60_000)), r.parts());
        assertEquals(10_000, r.parts().getFirst().lost());
        assertEquals(157_000, r.best());
        assertEquals(165_000, r.usual());
        assertEquals(155_000, r.ideal(), "o melhor de cada parte, com o tempo que fica fora delas");
    }

    @Test
    void theBestCountsEvenIfItIsOld() {
        run(40_000, 90_000, 0);
        for (int i = 0; i < Trainer.RECENT; i++) run(60_000, 100_000, 0);
        Trainer.Report r = Trainer.read(runs, "Paiva");
        assertEquals(Trainer.RECENT, r.runs());
        assertEquals(new Trainer.Part("blood", 60_000, 40_000), r.parts().getFirst());
        assertEquals(130_000, r.best());
    }

    @Test
    void saysIfItIsGettingFaster() {
        for (int i = 0; i < 4; i++) run(60_000, 100_000, 0);
        assertEquals(0, Trainer.read(runs, "Paiva").trend(), "poucas para comparar");
        for (int i = 0; i < 4; i++) run(60_000, 80_000, 0);
        assertEquals(-20_000, Trainer.read(runs, "Paiva").trend());
    }

    @Test
    void whereThePointsGoAndWhoKills() {
        for (int i = 0; i < 4; i++) {
            RunLog.Run r = run(60_000, 100_000, 0);
            r.score = i == 0 ? 305 : 280;
            r.skill = 90;
            r.explore = 80 + i;
            r.speed = 100;
            r.falls.add(new RunLog.Fall("Paiva", i == 0 ? "Goldor" : "Maxor", 5));
            r.falls.add(new RunLog.Fall("Outro", "Storm", 5));
        }
        run(60_000, 100_000, 0); // sem pontos: não entra na média
        Trainer.Report r = Trainer.read(runs, "Paiva");
        assertEquals(10, r.skill(), 1e-9);
        assertEquals(18.5, r.explore(), 1e-9);
        assertEquals(0, r.speed(), 1e-9);
        assertEquals(25, r.best300());
        assertEquals(4, r.deaths());
        assertEquals("Maxor", r.killer());
    }

    @Test
    void aFloorWithoutDeathsOrPointsHasNothingToSay() {
        for (int i = 0; i < 3; i++) run(60_000, 100_000, 0);
        Trainer.Report r = Trainer.read(runs, "Paiva");
        assertEquals("", r.killer());
        assertEquals(-1, r.best300());
    }
}
