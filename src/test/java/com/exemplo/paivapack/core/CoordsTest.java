package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class CoordsTest {
    private static String find(String text) {
        if (Coords.find(text).isEmpty()) return null;
        Coords c = Coords.find(text).getFirst();
        return c.x() + " " + c.y() + " " + c.z() + " [" + text.substring(c.start(), c.end()) + "]";
    }

    @Test void labeled() {
        assertEquals("-12 70 345 [x: -12, y: 70, z: 345]", find("Party > [MVP+] Ana: x: -12, y: 70, z: 345 | Boss"));
        assertEquals("1 2 3 [X:1 Y:2 Z:3]", find("Ana: X:1 Y:2 Z:3"));
        assertEquals("10 71 -4 [x: 10.5, y: 71.0, z: -4.9]", find("Ana: x: 10.5, y: 71.0, z: -4.9"));
    }

    @Test void plainNumbersOnlyInsideAPlayerMessage() {
        assertEquals("120 70 -300 [120 70 -300]", find("Ana: vem 120 70 -300 rapido"));
        assertEquals("120 70 -300 [120, 70, -300]", find("Ana: 120, 70, -300"));
        assertNull(find("Ganhou 120 70 300"));
    }

    @Test void moneyAndDatesAreNotCoordinates() {
        for (String t : new String[] {"Ana: vendi por 1,234,567 coins", "Ana: 10/12/2026", "Ana: 5 900 20", "Ana: oi"}) {
            assertNull(find(t), t);
        }
    }

    @Test void severalInOneMessage() {
        assertEquals(2, Coords.find("Ana: x: 1, y: 2, z: 3 e x: 4, y: 5, z: 6").size());
        assertEquals(6, Coords.find("Ana: 1 2 3 ou 4 5 6").getLast().z());
    }

    @Test void partySender() {
        assertEquals("Ana", Coords.sharedBy("Party > [MVP++] Ana: x: 1, y: 2, z: 3"));
        assertEquals("Bia_1", Coords.sharedBy("Co-op > Bia_1 ⚒: x: 1, y: 2, z: 3"));
        assertNull(Coords.sharedBy("[MVP+] Ana: x: 1, y: 2, z: 3"));
        assertNull(Coords.sharedBy("Ana: Party > Bia: x: 1, y: 2, z: 3"));
        assertNull(Coords.sharedBy("Party > Ana: 10 20 30")); // sem x:, y:, z: só marca com clique
    }

    @Test void note() {
        assertEquals("Boss de slayer", Coords.find("Ana: x: 1, y: 2, z: 3 | Boss de slayer").getFirst().note("Ana: x: 1, y: 2, z: 3 | Boss de slayer"));
        assertEquals("", Coords.find("Ana: x: 1, y: 2, z: 3").getFirst().note("Ana: x: 1, y: 2, z: 3"));
        assertEquals("x: 1, y: 2, z: -3", Coords.format(1, 2, -3));
    }
}
