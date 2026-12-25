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

    private static News of(RoomProgress.Told told) { return told == null ? null : told.news(); }

    private News map(Mark mark, Cell here, long now) { return of(progress.map(grid(mark), here, now)); }

    private News secrets(Mark mark, Cell here, String text, long now) { return of(progress.secrets(grid(mark), here, text, 0, now)); }

    @Test
    void tellsWhenTheRoomIsClearedAndThenWhenTheSecretsAreDone() {
        assertNull(map(Mark.NONE, A, 0));
        assertEquals(News.CLEARED, map(Mark.DONE, A, 1000));
        assertNull(map(Mark.DONE, A, 2000));
        assertNull(secrets(Mark.DONE, A, "2/3", 2000));
        assertEquals(News.SECRETS, secrets(Mark.DONE, A, "3/3", 2050), "na hora, sem esperar o mapa");
        assertNull(secrets(Mark.DONE, B, "3/3", 2100));
        assertNull(map(Mark.PERFECT, B, 3000), "o verde do mapa chega depois e não repete o aviso");
    }

    @Test
    void theTextOfTheRoomBeforeDoesNotCountForTheNewOne() {
        secrets(Mark.DONE, A, "4/5", 0);
        assertEquals(News.SECRETS, secrets(Mark.DONE, A, "5/5", 1000));
        assertNull(secrets(Mark.NONE, FAR, "5/5", 1100), "ainda é o texto da sala anterior");
        assertNull(secrets(Mark.NONE, FAR, "0/3", 1500));
        assertEquals(News.SECRETS, secrets(Mark.NONE, FAR, "3/3", 9000), "antes, este nunca aparecia");
    }

    @Test
    void theTotalHasToBeTheOneOfThisRoom() {
        assertNull(of(progress.secrets(grid(Mark.NONE), A, "1/3", 3, 0)));
        assertNull(of(progress.secrets(grid(Mark.NONE), A, "5/5", 3, 9000)));
        assertEquals(News.SECRETS, of(progress.secrets(grid(Mark.NONE), A, "3/3", 3, 9100)));
    }

    private News stars(int percent, int alive, long now) { return of(progress.stars(grid(Mark.NONE), A, percent, alive, now)); }

    @Test
    void theLastStarredMobAndTheScoreboardSayItBeforeTheMap() {
        assertNull(stars(30, 2, 0));
        assertNull(stars(30, 0, 5000), "o último caiu, mas o placar ainda não contou");
        assertEquals(News.CLEARED, stars(33, 0, 5800));
        map(Mark.NONE, A, 5900);
        assertNull(map(Mark.DONE, A, 8000), "o mapa chega depois e não repete");
    }

    @Test
    void aRoomClearedBySomeoneElseIsNotMine() {
        assertNull(stars(30, 2, 0));
        assertNull(stars(33, 2, 1000), "a soma subiu, e aqui ainda há mobs");
        assertNull(stars(33, 0, 9000), "o daqui caiu bem depois");
        progress.clear();
        assertNull(stars(30, 0, 0));
        assertNull(stars(33, 0, 1000), "sem nenhum mob com estrela visto não dá para saber");
    }

    @Test
    void roomsOfOthersAndRoomsAlreadyDoneAreQuiet() {
        assertNull(map(Mark.DONE, A, 0), "já estava limpa quando o jogador entrou");
        progress.clear();
        Cell nowhere = new Cell(3, 3);
        assertNull(map(Mark.NONE, nowhere, 0));
        assertNull(map(Mark.DONE, nowhere, 1000), "limpa por outra pessoa");
    }

    @Test
    void greenAtOnceMeansSecretsAndLeavingFastStillCounts() {
        map(Mark.NONE, A, 0);
        assertEquals(News.SECRETS, map(Mark.PERFECT, new Cell(3, 3), 4000));
        progress.clear();
        map(Mark.NONE, A, 0);
        assertNull(map(Mark.PERFECT, new Cell(3, 3), 9000));
    }
}
