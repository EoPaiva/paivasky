package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class LockedSlotsTest {
    private final List<Integer> locked = new ArrayList<>(List.of(2, 20));

    @Test
    void holdsTheSlotAndTheNumberKeysThatReachIt() {
        assertTrue(LockedSlots.holds(locked, 20, LockedSlots.NONE));
        assertTrue(LockedSlots.holds(locked, 5, 2), "o número 3 em cima de outro espaço levaria o item embora");
        assertFalse(LockedSlots.holds(locked, 5, 3));
        assertFalse(LockedSlots.holds(locked, LockedSlots.NONE, LockedSlots.NONE), "um espaço do baú não é do jogador");
    }

    @Test
    void theSameKeyLocksAndFrees() {
        assertTrue(LockedSlots.flip(locked, 7));
        assertFalse(LockedSlots.flip(locked, 7));
        assertEquals(List.of(2, 20), locked);
    }

    @Test
    void aFileEditedByHandLosesWhatIsNotASlot() {
        List<Integer> bad = new ArrayList<>(java.util.Arrays.asList(null, -1, 2, 2, 41));
        LockedSlots.fix(bad);
        assertEquals(List.of(2), bad);
    }
}
