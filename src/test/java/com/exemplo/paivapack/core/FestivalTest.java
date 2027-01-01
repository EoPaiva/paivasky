package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import org.junit.jupiter.api.Test;

class FestivalTest {
    /** O primeiro instante de um mês do SkyBlock. */
    private static final long MONTH = 1_560_275_700_000L + 100 * 37_200_000L;

    @Test void theFirstThreeDaysOfTheMonth() {
        assertEquals(3_600_000, Festival.left(MONTH));
        assertEquals(1, Festival.left(MONTH + 3_599_999));
        assertEquals(0, Festival.left(MONTH + 3_600_000));
        assertEquals(0, Festival.left(MONTH - 1));
    }

    @Test void sharksAndTheEnd() {
        Festival f = new Festival();
        assertFalse(f.shark("Squid", 1, MONTH));
        assertTrue(f.shark("Nurse Shark", 2, MONTH + 1000));
        assertTrue(f.shark("Great White Shark", 1, MONTH + 2000));
        assertEquals(3, f.total());
        assertNull(f.end("Party > Ana: FISHING FESTIVAL The festival has concluded!", MONTH + 3000));
        Notebook book = new Notebook();
        Festival.Result r = f.end("FISHING FESTIVAL The festival has concluded! Time to dry off and repair your rods!", MONTH + 3_600_000);
        assertEquals(Map.of("Nurse Shark", 2, "Great White Shark", 1), r.sharks());
        assertTrue(Festival.keep(book, r), "o primeiro é o recorde");
        assertEquals(3, book.get("festival.best"));
        assertEquals(0, f.total(), "o próximo começa do zero");
        assertNull(f.end("FISHING FESTIVAL The festival has concluded! Time to dry off and repair your rods!", MONTH + 3_600_100));
    }

    @Test void theMessageMayNeverCome() {
        Festival f = new Festival();
        f.shark("Blue Shark", 1, MONTH + 1000);
        assertNull(f.end("oi", MONTH + 3_600_000));
        assertEquals(1, f.end("", MONTH + 3_700_000).total(), "quem saiu da ilha não vê a mensagem");
    }

    @Test void aSmallerOneIsNotTheRecord() {
        Notebook book = new Notebook();
        book.set("festival.best", 10);
        assertFalse(Festival.keep(book, new Festival.Result(Map.of("Blue Shark", 3), 3)));
        assertEquals(10, book.get("festival.best"));
        assertEquals(1, book.get("festival.count"));
    }
}
