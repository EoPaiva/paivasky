package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.Hitches.Cause;
import com.exemplo.paivapack.core.Hitches.Sum;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class HitchesTest {
    private final Hitches hitches = new Hitches();

    private List<Cause> found() { return hitches.worst(0, 10).stream().map(Hitches.Hit::cause).toList(); }

    @Test
    void whoIsToBlame() {
        hitches.arrive(1_000);
        hitches.frame(3_000, 900, 0, "Hub");
        hitches.frame(20_000, 800, 400, "Hub");
        hitches.frame(30_000, 700, 300, "Hub");
        hitches.frame(40_000, 149, 149, "Hub"); // não se sente
        hitches.server(60_000, 600, "Hub"); // internet
        hitches.server(70_000, 1_500, "Hub");
        assertEquals(List.of(Cause.SERVER, Cause.ARRIVAL, Cause.MEMORY, Cause.GAME), found());
    }

    @Test
    void aFrozenGameReadsTheServerLate() {
        hitches.frame(10_000, 2_500, 0, "Hub");
        hitches.server(10_050, 1_600, "Hub");
        assertEquals(List.of(Cause.GAME), found());
        hitches.frame(20_000, 200, 0, "Hub"); // uma travadinha não explica quatro segundos de silêncio
        hitches.server(20_050, 4_000, "Hub");
        assertEquals(List.of(Cause.SERVER, Cause.GAME, Cause.GAME), found());
    }

    @Test
    void theWorstCauseComesFirstAndOldOnesStayOut() {
        hitches.frame(100_000, 5_000, 0, "Hub");
        hitches.frame(200_000, 300, 0, "Hub");
        hitches.frame(201_000, 200, 200, "Hub");
        hitches.frame(202_000, 400, 400, "Hub");
        assertEquals(List.of(Map.entry(Cause.MEMORY, new Sum(2, 600)), Map.entry(Cause.GAME, new Sum(1, 300))), hitches.causes(150_000));
        assertEquals(5_000, hitches.worst(0, 1).getFirst().took());
        for (int i = 0; i < 3_000; i++) hitches.frame(300_000 + i, 200, 0, "Hub");
        assertEquals(1_000, hitches.causes(0).getFirst().getValue().times()); // não cresce para sempre
    }
}
