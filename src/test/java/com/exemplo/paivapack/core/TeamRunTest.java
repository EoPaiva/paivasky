package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Mark;
import com.exemplo.paivapack.core.DungeonGrid.Room;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TeamRunTest {
    private static final Cell A = new Cell(0, 0);
    private static final Cell B = new Cell(1, 0);
    private static final Cell C = new Cell(2, 0);

    private static DungeonGrid grid(Mark big, Mark small) {
        return new DungeonGrid(5, 5, 16, List.of(new Room((byte) 63, List.of(A, B), big), new Room((byte) 66, List.of(C), small)), List.of());
    }

    @Test
    void whoIsThereWhenTheMarkShowsUpDidTheRoom() {
        TeamRun run = new TeamRun();
        run.update(grid(Mark.NONE, Mark.NONE), Map.of("Ana", A, "Bia", B, "Caio", C), 1000);
        run.update(grid(Mark.DONE, Mark.NONE), Map.of("Ana", A, "Bia", B, "Caio", C), 2000);
        run.update(grid(Mark.PERFECT, Mark.DONE), Map.of("Ana", A, "Bia", B, "Caio", C), 3000);
        assertEquals(1, run.part("Ana").shared);
        assertEquals(1, run.part("Bia").shared);
        assertEquals(1, run.part("Caio").alone);
        assertEquals(0, run.part("Ana").alone);
    }

    @Test
    void leavingJustBeforeTheMarkStillCounts() {
        TeamRun run = new TeamRun();
        run.update(grid(Mark.NONE, Mark.NONE), Map.of("Ana", C, "Bia", A), 1000);
        run.update(grid(Mark.NONE, Mark.DONE), Map.of("Ana", A, "Bia", A), 60_000);
        assertEquals(1, run.part("Ana").alone, "foi a última a passar por lá");
        assertEquals(0, run.part("Bia").rooms());
    }

    @Test
    void roomsAlreadyDoneBelongToNobody() {
        TeamRun run = new TeamRun();
        run.update(grid(Mark.DONE, Mark.NONE), Map.of("Ana", A), 1000);
        run.update(grid(Mark.PERFECT, Mark.NONE), Map.of("Ana", A), 2000);
        assertEquals(0, run.part("Ana").rooms());
    }

    @Test
    void theStorySaysOnlyWhatIsKnown() {
        TeamRun.Part p = new TeamRun.Part();
        p.name = "Ana";
        p.alone = 1;
        assertEquals("1 sala", p.story());
        p.shared = 3;
        p.secrets = 12;
        assertEquals("4 salas, 1 sem ajuda, 12 secrets", p.story());
        assertEquals("Ana: 4 salas, 12 secrets", TeamRun.line(List.of(p)));
        p.guess = true;
        assertEquals("4 salas, 1 sem ajuda, ~12 secrets", p.story());
        assertEquals("Ana: 4 salas, ~12 secrets", TeamRun.line(List.of(p)));
    }
}
