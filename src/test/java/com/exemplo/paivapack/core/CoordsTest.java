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

    private static String by(String text) { return Coords.sharedBy(text, "Bia_1"::equals); }

    @Test void whoSentItInAnyChat() {
        for (String from : new String[] {"Party > [MVP++] Ana: ", "Co-op > Ana ⚒: ", "Guild > [VIP] Ana [Officer]: ", "Officer > Ana: ", "From [MVP+] Ana: ", "[MVP+] Ana: ", "[312] ♣ [MVP+] Ana: ", "[45] Ana: "}) {
            assertEquals("Ana", by(from + "x: 1, y: 2, z: 3"), from);
            assertEquals("Ana", by(from + "vem 123 439 -111"), from);
            assertNull(by(from + "3 2 1"), from);
        }
        assertEquals("Bia_1", by("Bia_1: 123 70 -111")); // sem rank nem nível: só se for alguém do lobby
        for (String t : new String[] {"To [MVP+] Ana: 123 70 -111", "[NPC] Jacob: 123 70 -111", "Fetchur: 123 70 -111", "Teleported to 123, 70, -111", "Kill Combo: x: 1, y: 2, z: 3"}) assertNull(by(t), t);
    }

    @Test void messyOnesAreRead() {
        for (String t : new String[] {"123 439 -111", "123, 439, -111", "123,439,-111", "123/439/-111", "123 / 439 / -111", "123 | 439 | -111", "123;439;-111", "(123 439 -111)", "[123, 439, -111]",
                "vem 123 439 -111.", "123 439 -111, rapido", "coords:123 439 -111", "123   439   -111", "123.5 439.0 -111.9", "123 439 \u2212111", "x123 y439 z-111", "x=123 y=439 z=-111",
                "X:123/Y:439/Z:-111", "x 123 y 439 z -111", "x123y439z-111", "123x 439y -111z"}) {
            var found = Coords.find("Party > [MVP+] Ana: " + t);
            assertEquals(1, found.size(), t);
            assertEquals("123 439 -111", found.getFirst().x() + " " + found.getFirst().y() + " " + found.getFirst().z(), t);
            assertEquals("Ana", by("Party > [MVP+] Ana: " + t), t);
        }
    }

    @Test void gluedNumbersCanBeMoney() {
        assertEquals("512 106 623 [512,106,623]", find("Ana: 512,106,623")); // Crystal Hollows, sozinha na mensagem
        for (String t : new String[] {"vendi por 512,106,623", "512,106,623 coins", "250,000,000", "1,234,567", "1,234,567,890", "12:30:45", "1.2.3.4", "10 20 30k", "25/12/26", "as 12:30 70 -40"}) assertNull(find("Ana: " + t), t);
    }

    @Test void aCountdownInThePartyIsNotAPlace() {
        assertNull(by("Party > Ana: 3 2 1"));
        assertNull(by("Party > Ana: oi"));
        assertEquals("Ana", by("Party > Ana: x: 1, y: 2, z: 3"));
        assertEquals("Ana", by("Party > Ana: 3 70 -40"));
    }

    @Test void note() {
        assertEquals("Boss de slayer", Coords.find("Ana: x: 1, y: 2, z: 3 | Boss de slayer").getFirst().note("Ana: x: 1, y: 2, z: 3 | Boss de slayer"));
        assertEquals("", Coords.find("Ana: x: 1, y: 2, z: 3").getFirst().note("Ana: x: 1, y: 2, z: 3"));
        assertEquals("x: 1, y: 2, z: -3", Coords.format(1, 2, -3));
    }
}
