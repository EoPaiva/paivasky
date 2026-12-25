package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.DungeonData.Secret;
import com.exemplo.paivapack.core.DungeonData.Step;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class SecretTakerTest {
    private final List<Secret> left = new ArrayList<>(List.of(new Secret("chest", 5, 70, 5), new Secret("item", 20, 70, 20), new Secret("bat", 10, 75, 25),
            new Secret("wither", 25, 70, 3), new Secret("lever", 1, 70, 1)));
    private final RouteRun run = new RouteRun(List.of(step("interact", 5, 70, 5), step("item", 22, 71, 20), step("bat", 2, 80, 9), step("exit", 30, 70, 15)));

    private static Step step(String type, int x, int y, int z) { return new Step(null, null, null, null, null, null, type, new int[] {x, y, z}); }

    @Test void theBatLeavesBothListsEvenWhenTheyDisagree() {
        assertNotNull(SecretTaker.took(left, run, "bat", 14, 78, 14, 16));
        assertTrue(left.stream().noneMatch(s -> s.kind().equals("bat")));
        assertEquals(1, run.index());
    }

    @Test void anItemPickedUpNearItsPlace() {
        assertNotNull(SecretTaker.took(left, run, "item", 21, 70, 20, 5));
        assertTrue(left.stream().noneMatch(s -> s.kind().equals("item")));
        assertEquals(1, run.index());
        assertNull(SecretTaker.took(left, run, "item", 21, 70, 20, 5), "o mesmo item não conta duas vezes");
    }

    @Test void farItemsAreSomethingElse() {
        assertNull(SecretTaker.took(left, run, "item", 5, 70, 5, 5));
        assertEquals(5, left.size());
        assertEquals(0, run.index());
    }

    @Test void aChestNeedsItsOwnPlace() {
        assertNull(SecretTaker.took(left, run, "chest", 8, 70, 5, 1.5));
        assertNotNull(SecretTaker.took(left, run, "chest", 5, 70, 5, 1.5));
        assertEquals(1, run.index());
    }

    @Test void aLockedChestComesBack() {
        SecretTaker.Taken taken = SecretTaker.took(left, run, "chest", 5, 70, 5, 1.5);
        SecretTaker.giveBack(left, run, taken);
        assertEquals(5, left.size());
        assertEquals(0, run.index());
        assertEquals("interact", run.current().type());
    }

    @Test void theCountGrewAndNothingElseSaidWhy() {
        SecretTaker.Taken taken = SecretTaker.nearest(left, run, 25, 70, 5, 5);
        assertEquals("wither", taken.secret().kind());
        assertNull(SecretTaker.nearest(left, run, 1, 70, 0, 5), "alavanca não é secret");
    }

    @Test void roomsWithoutARoute() {
        assertNotNull(SecretTaker.took(left, null, "wither", 25, 70, 3, 1.5));
        assertEquals(4, left.size());
    }

    @Test void theExitIsNotASecret() {
        SecretTaker.took(left, run, "chest", 5, 70, 5, 1.5);
        SecretTaker.took(left, run, "item", 21, 70, 20, 5);
        SecretTaker.took(left, run, "bat", 14, 78, 14, 16);
        assertTrue(run.collected(), "só a saída sobrou");
    }
}
