package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class HoopsTest {
    private final Map<String, double[]> known = new HashMap<>();
    private final Hoops hoops = new Hoops();

    private void bar(String time, String count, double x) { assertTrue(hoops.hear("CHICKEN RACING " + time + "     " + count + "   JUMP", x, 100, 0, known)); }

    @Test
    void eachHoopIsLearnedWhenTheCounterGoesUp() {
        bar("00:01.000", "0/9", 5);
        assertNull(hoops.ahead(known, 0), "a primeira ele ainda não conhece");
        bar("00:04.000", "1/9", 20);
        bar("00:04.100", "1/9", 21);
        bar("00:08.000", "2/9", 40);
        assertEquals(2, known.size());
        // Caiu e tentou de novo: agora as duas aparecem
        bar("00:00.500", "0/9", 5);
        assertEquals(1, hoops.next());
        assertArrayEquals(new double[] {20, 100, 0}, hoops.ahead(known, 0));
        assertArrayEquals(new double[] {40, 100, 0}, hoops.ahead(known, 1));
        assertNull(hoops.ahead(known, 2));
        bar("00:04.000", "1/9", 22);
        assertArrayEquals(new double[] {40, 100, 0}, hoops.ahead(known, 0));
        assertArrayEquals(new double[] {21, 100, 0}, known.get("0.1"), "a segunda passagem acerta o lugar");
    }

    @Test
    void theCounterOfTheNextCluckpointIsAnotherList() {
        bar("00:01.000", "8/9", 5);
        bar("00:02.000", "9/9", 90);
        assertNull(hoops.ahead(known, 0));
        bar("00:03.000", "0/9", 100);
        bar("00:04.000", "1/9", 110);
        assertArrayEquals(new double[] {90, 100, 0}, known.get("0.9"));
        assertArrayEquals(new double[] {110, 100, 0}, known.get("1.1"));
        assertNull(known.get("0.1"));
    }

    @Test
    void aMissedMessageDoesNotInventAHoop() {
        bar("00:01.000", "1/9", 5);
        bar("00:09.000", "4/9", 80);
        assertTrue(known.isEmpty());
        assertFalse(hoops.hear("❤ 1200/1200   ✎ 300/300 Mana", 0, 0, 0, known));
    }
}
