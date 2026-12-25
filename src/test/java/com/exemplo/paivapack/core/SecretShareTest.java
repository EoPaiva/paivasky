package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Mark;
import com.exemplo.paivapack.core.DungeonGrid.Room;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SecretShareTest {
    private static final Cell A = new Cell(0, 0);
    private static final Cell B = new Cell(1, 0);
    private static final Cell C = new Cell(2, 0);
    private final SecretShare share = new SecretShare();
    private long now = 1000;

    private static DungeonGrid grid(Mark a, Mark b, Mark c) {
        return new DungeonGrid(5, 5, 16, List.of(new Room((byte) 63, List.of(A), a), new Room((byte) 63, List.of(B), b), new Room((byte) 63, List.of(C), c)), List.of());
    }

    private static final DungeonGrid OPEN = grid(Mark.NONE, Mark.NONE, Mark.NONE);

    /** Eu jogo sempre como "Eu". O tempo anda seis segundos: o suficiente para tudo assentar. */
    private void look(DungeonGrid grid, Map<String, Cell> where, String bar, int total) {
        share.update(grid, where, "Eu", bar, total, now);
        now += 6000;
        share.update(grid, where, "Eu", bar, total, now);
        now += 100;
    }

    @Test
    void withoutTheTeamTotalOthersAreUnknown() {
        look(OPEN, Map.of("Eu", A, "Ana", B), "0/5", -1);
        look(OPEN, Map.of("Eu", A, "Ana", B), "2/5", -1);
        assertEquals(Map.of("Eu", 2), share.result("Eu"));
    }

    @Test
    void myNumberIsSureOnlyWhenIWasAloneInTheRoom() {
        look(OPEN, Map.of("Eu", A, "Ana", B), "0/5", 0);
        look(OPEN, Map.of("Eu", A, "Ana", B), "2/5", 2);
        assertEquals(2, share.mine("Eu"));
        assertTrue(share.sure());
        look(OPEN, Map.of("Eu", A, "Ana", A), "4/5", 4);
        assertEquals(3, share.mine("Eu"));
        assertFalse(share.sure());
    }

    @Test
    void aSecretTakenRightAfterEnteringCounts() {
        look(OPEN, Map.of("Eu", A), "0/5", 0);
        share.update(OPEN, Map.of("Eu", B), "Eu", "0/5", 0, now);
        share.update(OPEN, Map.of("Eu", B), "Eu", "0/4", 0, now + 300);
        share.update(OPEN, Map.of("Eu", B), "Eu", "1/4", 0, now + 900);
        assertEquals(1, share.mine("Eu"));
    }

    @Test
    void whatIFoundBeforeTheTotalShowedIsNotTakenFromOthers() {
        look(OPEN, Map.of("Eu", A, "Ana", B), "0/5", -1);
        look(OPEN, Map.of("Eu", A, "Ana", B), "2/5", -1);
        look(OPEN, Map.of("Eu", A, "Ana", B), "2/5", 2);
        look(OPEN, Map.of("Eu", A, "Ana", B), "2/5", 5);
        assertEquals(Map.of("Eu", 2, "Ana", 3), share.result("Eu"));
    }

    @Test
    void nothingIsKnownBeforeAnyNumber() {
        look(OPEN, Map.of("Eu", A, "Ana", B), "", -1);
        assertEquals(-1, share.mine("Eu"));
        assertEquals(Map.of(), share.result("Eu"));
    }

    @Test
    void theRoomCounterSaysItWasMe() {
        look(OPEN, Map.of("Eu", A, "Ana", B), "0/5", 0);
        look(OPEN, Map.of("Eu", A, "Ana", B), "2/5", 2);
        assertEquals(Map.of("Eu", 2, "Ana", 0), share.result("Eu"));
    }

    @Test
    void aRiseElsewhereIsNotMine() {
        look(OPEN, Map.of("Eu", A, "Ana", B), "1/5", 1);
        look(OPEN, Map.of("Eu", A, "Ana", B), "1/5", 4);
        assertEquals(3, share.result("Eu").get("Ana"));
        assertEquals(0, share.result("Eu").get("Eu"));
    }

    @Test
    void theTeamTotalMayComeBeforeOrAfterTheRoomCounter() {
        Map<String, Cell> where = Map.of("Eu", A, "Ana", B);
        look(OPEN, where, "0/5", 0);
        share.update(OPEN, where, "Eu", "0/5", 1, now);
        share.update(OPEN, where, "Eu", "1/5", 1, now + 500);
        now += 8000;
        share.update(OPEN, where, "Eu", "2/5", 1, now);
        share.update(OPEN, where, "Eu", "2/5", 2, now + 4000);
        now += 12_000;
        look(OPEN, where, "2/5", 2);
        assertEquals(Map.of("Eu", 2, "Ana", 0), share.result("Eu"));
    }

    @Test
    void whoIsInAFinishedRoomDidNotFindIt() {
        DungeonGrid done = grid(Mark.NONE, Mark.PERFECT, Mark.NONE);
        look(done, Map.of("Eu", A, "Ana", B, "Bia", C), "0/5", 0);
        look(done, Map.of("Eu", A, "Ana", B, "Bia", C), "0/5", 2);
        assertEquals(Map.of("Eu", 0, "Ana", 0, "Bia", 2), share.result("Eu"));
    }

    @Test
    void theLastSecretOfARoomStillCounts() {
        Map<String, Cell> where = Map.of("Eu", A, "Ana", B, "Bia", C);
        look(OPEN, where, "0/5", 0);
        share.update(grid(Mark.NONE, Mark.PERFECT, Mark.DONE), where, "Eu", "0/5", 1, now);
        now += 6000;
        look(grid(Mark.NONE, Mark.PERFECT, Mark.DONE), where, "0/5", 1);
        assertEquals(1, share.result("Eu").get("Ana"), "a sala dela acabou de ficar completa");
    }

    @Test
    void whenItCouldBeTwoTheySplitAndTheSumStaysRight() {
        look(OPEN, Map.of("Eu", A, "Ana", B, "Bia", C), "0/5", 0);
        look(OPEN, Map.of("Eu", A, "Ana", B, "Bia", C), "0/5", 7);
        Map<String, Integer> all = share.result("Eu");
        assertEquals(0, all.get("Eu"));
        assertEquals(7, all.get("Ana") + all.get("Bia"));
        assertTrue(Math.abs(all.get("Ana") - all.get("Bia")) <= 1);
    }

    @Test
    void enteringARoomSomeoneStartedIsNotFindingItsSecrets() {
        look(OPEN, Map.of("Eu", A, "Ana", B), "0/5", 0);
        look(OPEN, Map.of("Eu", A, "Ana", B), "0/5", 3);
        // O número da sala anterior ainda aparece um pouco depois de entrar
        look(OPEN, Map.of("Eu", B, "Ana", C), "3/4", 3);
        look(OPEN, Map.of("Eu", B, "Ana", C), "4/4", 4);
        assertEquals(Map.of("Eu", 1, "Ana", 3), share.result("Eu"));
    }

    @Test
    void secretsFromBeforeTheFirstLookHaveNoOwner() {
        look(OPEN, Map.of("Eu", A, "Ana", B), "2/5", 9);
        assertEquals(Map.of("Eu", 0, "Ana", 0), share.result("Eu"));
    }
}
