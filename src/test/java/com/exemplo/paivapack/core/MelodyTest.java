package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MelodyTest {
    @Test
    void readsHowPeopleWriteIt() {
        assertEquals(new Melody.Said("Ana", 2, 3), Melody.read("Party > [MVP+] Ana: Melody 2/3", "Eu"));
        assertEquals(new Melody.Said("Ana", 0, 4), Melody.read("Party > Ana ✪: I ❤ Melody", "Eu"));
        assertEquals(new Melody.Said("Ana", 3, 4), Melody.read("Party > Ana: melody 3/4", "Eu"));
        assertEquals(new Melody.Said("Ana", 1, 4), Melody.read("Party > [VIP] Ana: melody terminal is at 33%", "Eu"));
        assertEquals(new Melody.Said("Ana", 2, 4), Melody.read("Party > Ana: melody 66%", "Eu"));
        assertEquals(new Melody.Said("Ana", 3, 4), Melody.read("Party > Ana: melody 75%", "Eu"));
    }

    @Test
    void ignoresOtherTalkAndMyself() {
        assertNull(Melody.read("Party > Ana: 2/3 terms", "Eu"));
        assertNull(Melody.read("Party > Eu: Melody 2/3", "Eu"));
        assertNull(Melody.read("[MVP] Ana: Melody 2/3", "Eu"));
        assertEquals(new Melody.Said("Ana", 0, 4), Melody.read("Party > Ana: melody 9/3", "Eu"));
    }

    @Test
    void myProgressIsTheRowsAlreadyGreen() {
        assertEquals(0, Melody.done(Set.of()));
        assertEquals(0, Melody.done(Set.of(16)));
        assertEquals(1, Melody.done(Set.of(25)));
        assertEquals(3, Melody.done(Set.of(43, 2)));
    }
}
