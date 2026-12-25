package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BossBarTextTest {
    @Test
    void healthByFloor() {
        assertEquals("6/12", BossBarText.health("The Watcher", "F4", 0.5));
        assertEquals("15/15", BossBarText.health("The Watcher", "M7", 1));
        assertEquals("3/4", BossBarText.health("Thorn", "F4", 0.75));
        assertEquals("6/6", BossBarText.health("Thorn", "M4", 1));
        assertEquals("50M/100M", BossBarText.health("Maxor", "F7", 0.5));
        assertEquals("400M/800M", BossBarText.health("﴾ Maxor ﴿", "M7", 0.5));
        assertEquals("1B/1B", BossBarText.health("Storm", "M7", 1));
        assertEquals("1.2B/1.2B", BossBarText.health("Goldor", "M7", 1));
        assertEquals("250M/1B", BossBarText.health("Necron", "F7", 0.25));
    }

    @Test
    void othersStayAsTheyAre() {
        assertNull(BossBarText.health("Ender Dragon", "F7", 1));
        assertNull(BossBarText.health("Maxor", "", 1));
        assertNull(BossBarText.health("Maxor", "F3", 1));
    }
}
