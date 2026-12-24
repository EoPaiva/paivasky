package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class LeapListTest {
    private static final List<LeapList.Head> HEADS = List.of(new LeapList.Head(11, "[MVP+] Zeca"), new LeapList.Head(12, "Ana"),
            new LeapList.Head(13, "Bia_2"), new LeapList.Head(14, "Go Back"));

    @Test void sameOrderByClassWithTheDeadLast() {
        List<LeapList.Mate> all = LeapList.of(HEADS, Map.of("Zeca", "Archer", "Bia_2", "Mage"));
        assertEquals(List.of("Zeca", "Bia_2", "Ana"), all.stream().map(LeapList.Mate::name).toList());
        assertEquals(11, all.getFirst().slot());
        assertTrue(all.getLast().dead());
        assertFalse(all.getFirst().dead());
    }

    @Test void nobodyIsDeadBeforeTheTabArrives() {
        assertTrue(LeapList.of(HEADS, Map.of()).stream().noneMatch(LeapList.Mate::dead));
        assertTrue(LeapList.of(List.of(), Map.of()).isEmpty());
    }
}
