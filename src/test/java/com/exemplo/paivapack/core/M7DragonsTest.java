package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class M7DragonsTest {
    private final M7Dragons all = new M7Dragons();

    private void two() {
        assertEquals(M7Dragons.Dragon.POWER, all.flame(27, 59, 0));
        assertEquals(M7Dragons.Dragon.ICE, all.flame(84.5, 94, 0));
    }

    @Test
    void flamesStartTheCountOnlyOnce() {
        two();
        assertNull(all.flame(27, 59, 3));
        assertNull(all.flame(50, 80, 3)); // longe de todas as estátuas
        assertEquals(97, all.left(M7Dragons.Dragon.POWER, 3));
        assertEquals(0, all.left(M7Dragons.Dragon.SOUL, 3));
    }

    @Test
    void healerAndTankTakeTheOtherOne() {
        two();
        assertEquals(M7Dragons.Dragon.POWER, all.target("Archer", 5));
        assertEquals(M7Dragons.Dragon.ICE, all.target("Healer", 5));
        assertEquals(M7Dragons.Dragon.ICE, all.target("Tank", 5));
    }

    @Test
    void aloneEveryoneGoesToTheSame() {
        all.flame(56, 125, 0);
        assertEquals(M7Dragons.Dragon.SOUL, all.target("Tank", 5));
        assertNull(new M7Dragons().target("Tank", 5));
    }

    @Test
    void reportsTheKill() {
        two();
        all.spawned(7, 27, 59, 100);
        all.health(7, 0.9F, 640_000_000);
        all.arrow("Archer", 110);
        all.arrow("Archer", 120);
        all.arrow("Archer", 160); // tarde demais para matar antes de ele andar
        all.sprayed(28, 60, 112);
        all.sprayed(28, 60, 118);
        assertEquals(640_000_000, all.alive().get(M7Dragons.Dragon.POWER).health());
        M7Dragons.Report r = all.gone(7, 148);
        assertEquals(new M7Dragons.Report(M7Dragons.Dragon.POWER, 48, 2, 12), r);
        assertNull(all.gone(7, 150));
        assertTrue(all.alive().isEmpty());
    }

    @Test
    void aCountThatNeverBecameADragonEnds() {
        two();
        all.clean(130);
        assertNull(all.target("Mage", 130));
        assertEquals(M7Dragons.Dragon.POWER, all.flame(27, 59, 200));
    }

    @Test
    void theNearestStatueNamesIt() { assertEquals("Flame", M7Dragons.near(80, 60).label()); }

    @Test
    void theBoardSaysWhoIsAlive() {
        assertTrue(M7Dragons.listed("Power Dragon 1B❤", M7Dragons.Dragon.POWER));
        assertTrue(M7Dragons.listed(" Ice Dragon 850.5M", M7Dragons.Dragon.ICE));
        assertFalse(M7Dragons.listed("Ice Dragon 850M", M7Dragons.Dragon.POWER));
        assertFalse(M7Dragons.listed("Soul Dragon 0❤", M7Dragons.Dragon.SOUL));
        assertFalse(M7Dragons.listed("Cleared: 100% (300)", M7Dragons.Dragon.FLAME));
    }
}
