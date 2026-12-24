package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Mark;
import com.exemplo.paivapack.core.RoomProgress.News;
import java.util.List;
import org.junit.jupiter.api.Test;

class RoomProgressTest {
    private static final Cell A = new Cell(1, 0);
    private static final Cell B = new Cell(2, 0);
    private static final Cell FAR = new Cell(5, 5);
    private final RoomProgress progress = new RoomProgress();

    private static DungeonGrid grid(Mark mark) {
        return new DungeonGrid(5, 5, 16, List.of(new DungeonGrid.Room((byte) 63, List.of(A, B), mark), new DungeonGrid.Room((byte) 63, List.of(FAR), mark)), List.of());
    }

    @Test
    void tellsWhenTheRoomIsClearedAndThenWhenTheSecretsAreDone() {
        assertNull(progress.map(grid(Mark.NONE), A, 0));
        assertEquals(News.CLEARED, progress.map(grid(Mark.DONE), A, 1000));
        assertNull(progress.map(grid(Mark.DONE), A, 2000));
        assertNull(progress.secrets(grid(Mark.DONE), A, "2/3"));
        assertEquals(News.SECRETS, progress.secrets(grid(Mark.DONE), A, "3/3"));
        assertNull(progress.secrets(grid(Mark.DONE), B, "3/3"));
        assertNull(progress.map(grid(Mark.PERFECT), B, 3000), "o verde do mapa chega depois e não repete o aviso");
    }

    @Test
    void roomsOfOthersAndRoomsAlreadyDoneAreQuiet() {
        assertNull(progress.map(grid(Mark.DONE), A, 0), "já estava limpa quando o jogador entrou");
        progress.clear();
        Cell nowhere = new Cell(3, 3);
        assertNull(progress.map(grid(Mark.NONE), nowhere, 0));
        assertNull(progress.map(grid(Mark.DONE), nowhere, 1000), "limpa por outra pessoa");
    }

    @Test
    void greenAtOnceMeansSecretsAndLeavingFastStillCounts() {
        progress.map(grid(Mark.NONE), A, 0);
        assertEquals(News.SECRETS, progress.map(grid(Mark.PERFECT), new Cell(3, 3), 4000));
        progress.clear();
        progress.map(grid(Mark.NONE), A, 0);
        assertNull(progress.map(grid(Mark.PERFECT), new Cell(3, 3), 9000));
    }
}
