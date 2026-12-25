package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LividWatchTest {
    private final LividWatch watch = new LividWatch();

    @Test
    void theWoolCountsWithoutEverSeeingTheBlindness() {
        assertEquals("", watch.look("Hockey", false, 1, 0), "só há um: a lã pode ser a de outra luta");
        assertEquals("", watch.look("Hockey", false, 9, 10));
        assertEquals("Hockey", watch.look("Hockey", false, 9, 70), "antes, sem ver a cegueira ele nunca aparecia");
    }

    @Test
    void theBlindnessOrAChangeMakesItFaster() {
        assertEquals("", watch.look("Frog", true, 0, 0));
        assertEquals("Frog", watch.look("Frog", false, 0, 40));
        watch.clear();
        watch.changed("Scream");
        assertEquals("Scream", watch.look("", false, 0, 50));
    }

    @Test
    void itFollowsTheColourWhenItChanges() {
        watch.changed("Scream");
        assertTrue(watch.news(watch.look("", false, 9, 0)));
        assertFalse(watch.news(watch.look("", false, 9, 1)));
        watch.changed("Arcade");
        assertTrue(watch.news(watch.look("", false, 9, 2)));
        assertFalse(watch.news(""));
    }

    @Test
    void howLongUntilHeTakesDamage() {
        watch.hear("Ana: [BOSS] Livid: Welcome, you've arrived right on time. I am Livid, the Master of Shadows.", 5);
        assertEquals(0, watch.safe(5));
        watch.hear("[BOSS] Livid: Welcome, you've arrived right on time. I am Livid, the Master of Shadows.", 10);
        assertEquals(340, watch.safe(10));
        assertEquals(40, watch.safe(310));
        assertEquals(0, watch.safe(400));
    }
}
