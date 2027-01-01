package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class LitterbugsTest {
    private final Litterbugs bugs = new Litterbugs();
    private final UUID one = new UUID(0, 1), two = new UUID(0, 2);

    @Test void hiddenKeepsTheHeightItWasSeenAt() {
        bugs.seen(one, 100, 64, 100, 0);
        assertNull(bugs.lifted(one));
        assertTrue(bugs.spots(0).isEmpty());
        bugs.seen(one, 100, 1, 100, 1_000);
        assertEquals(64.0, bugs.lifted(one));
        assertEquals("8.0s", bugs.spots(1_000).getFirst().text());
        bugs.seen(one, 100, 64, 100, 5_000);
        assertNull(bugs.lifted(one));
        assertTrue(bugs.spots(5_000).isEmpty());
    }

    @Test void theCountGoesOnWhileItStaysHidden() {
        bugs.seen(one, 100, 64, 100, 0);
        for (long now = 0; now <= 9_000; now += 500) bugs.seen(one, 100, 1, 100, now);
        assertEquals(0x55FF55, bugs.spots(2_900).getFirst().color());
        assertEquals("5.0s", bugs.spots(3_000).getFirst().text());
        assertEquals(0xFFFF55, bugs.spots(3_000).getFirst().color());
        assertEquals(0xFF5555, bugs.spots(6_000).getFirst().color());
        assertEquals("Moving soon..", bugs.spots(8_000).getFirst().text());
        assertEquals(0xFFFFFF, bugs.spots(8_000).getFirst().color());
    }

    @Test void neverSeenOutsideUsesTheKnownBurrows() {
        bugs.seen(one, 15, 1, -66.5, 0);
        assertEquals(73.0, bugs.lifted(one));
        assertEquals(69.0, Litterbugs.known(10, -75));
        assertEquals(85.0, Litterbugs.known(0, -62));
        bugs.seen(two, 500, 1, 500, 0);
        assertNull(bugs.lifted(two));
        assertEquals(1, bugs.spots(0).size());
    }

    @Test void farAwayIsStillRememberedUntilCaught() {
        bugs.seen(one, 100, 64, 100, 0);
        bugs.seen(one, 100, 1, 100, 100);
        bugs.pass();
        assertTrue(bugs.spots(200).getFirst().away());
        assertTrue(bugs.spots(100 + Litterbugs.LOST + 1).isEmpty());
        bugs.seen(two, 300, 64, 300, 200);
        bugs.caught(101, 101);
        assertTrue(bugs.spots(200).isEmpty());
        bugs.seen(two, 300, 1, 300, 300);
        assertEquals(two, bugs.spots(300).getFirst().id());
    }
}
