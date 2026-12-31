package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.SafariList.Biome;
import org.junit.jupiter.api.Test;

/** Os casos são os da referência (Sparkling Mutuals 6.1.0). */
class HauntedTest {
    private static final String GO = "[MOB] Hideyho: Close your eyes and then come find me!", FOUND = "[MOB] Hideyho: Hehe, you found me!";

    @Test
    void theTwentySpots() {
        assertEquals(20, Hideyho.SPOTS.size());
        assertEquals("Fora, cemitério", Hideyho.SPOTS.get(2).label());
        assertEquals("Dentro, sótão", Hideyho.SPOTS.get(7).label());
        for (Hideyho.Spot s : Hideyho.SPOTS) {
            assertEquals(Biome.HAUNTED, SafariList.at(s.x() + 0.5, s.y(), s.z() + 0.5), s.toString());
            assertSame(s, Hideyho.near(s.x() + 0.9, s.y() + 0.5, s.z()));
        }
        assertEquals(java.util.Set.of(0, 2, 3, 5, 9), java.util.stream.IntStream.range(0, 20).filter(i -> !Hideyho.SPOTS.get(i).inside()).boxed().collect(java.util.stream.Collectors.toSet()));
        assertEquals(-4, Hideyho.near(-3.7, 68, -62.2).x());
        assertNull(Hideyho.near(-4, 45, -64), "ainda debaixo da terra");
        assertNull(Hideyho.near(100, 70, 100));
        assertFalse(Hideyho.inside(100, -60));
    }

    @Test
    void saysTheFirstPlaceAndThenTheHidingOne() {
        Hideyho h = new Hideyho();
        Hideyho.Spot before = Hideyho.SPOTS.get(1), after = Hideyho.SPOTS.get(5);
        assertNull(h.settled(null, 0));
        assertEquals(before, h.settled(before, 0));
        assertNull(h.settled(before, 100), "uma vez só");
        h.heard(FOUND, before, 1000); // o cumprimento do começo não encerra nada
        h.heard("Party > Ana: " + GO, before, 1500);
        assertFalse(h.searching());
        h.heard(GO, before, 2000);
        h.heard("[MOB] Hideyho: No peeking!", after, 3000);
        assertTrue(h.searching());
        assertNull(h.settled(before, 4000), "ele ainda não saiu do lugar");
        assertEquals(after, h.settled(after, 6000));
        assertNull(h.settled(before, 7000));
        h.heard(GO, after, 8000);
        assertFalse(h.searching(), "uma procura por partida");
        h.clear();
        assertEquals(after, h.settled(after, 9000));
        h.clear();
        h.heard(GO, null, 0);
        assertNull(h.settled(null, 90_001));
        assertFalse(h.searching(), "demorou demais");
        h.clear();
        h.heard(GO, null, 0);
        h.heard("[MOB] Hideyho: Aah! You found me!", after, 10);
        assertNull(h.settled(after, 20), "já foi achado");
    }

    @Test
    void theCapsuleClock() {
        DoomClock d = new DoomClock();
        assertEquals(-1, d.left(500, 98, 4));
        assertFalse(d.start("Party > Ana: " + DoomClock.STIRS, 500));
        assertTrue(d.start(DoomClock.STIRS, 500));
        assertEquals(94, d.left(500, 98, 4));
        assertFalse(d.start(DoomClock.STIRS, 550), "a frase repetida não recomeça");
        assertEquals(1, d.left(593, 98, 4));
        assertEquals(0, d.left(594, 98, 4));
        assertEquals(0, d.left(633, 98, 4));
        assertEquals(-1, d.left(634, 98, 4));
        assertEquals(0, d.left(500, 2, 40), "antecedência maior que a espera");
        d.stop();
        assertEquals(-1, d.left(501, 98, 4));
        assertFalse(d.start(DoomClock.STIRS, 700));
        d.clear();
        assertTrue(d.start(DoomClock.STIRS, 700));
    }
}
