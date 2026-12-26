package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.DungeonGrid.Cell;
import java.util.List;
import org.junit.jupiter.api.Test;

/** A sala (0, 0) vai de -200 a -170; os quatro cantos dela ficam em -192 e -177. */
class CornersTest {
    private static final List<Cell> ONE = List.of(new Cell(0, 0));

    @Test void aCornerSeenIsNotLookedAtAgain() {
        Corners c = new Corners();
        assertEquals(3, c.left(ONE, -192, -192).size());
        assertEquals(2, c.left(ONE, -178, -190).size());
        assertEquals(2, c.left(ONE, -192, -192).size());
        c.left(ONE, -192, -178);
        assertTrue(c.left(ONE, -177, -177).isEmpty());
    }

    @Test void anotherRoomStartsOver() {
        Corners c = new Corners();
        c.left(ONE, -192, -192);
        List<Cell> two = List.of(new Cell(1, 0), new Cell(2, 0));
        assertEquals(8, c.left(two, -152, -152).size() + 0, "no meio da sala nenhum canto está perto");
        assertEquals(3, c.left(ONE, -192, -192).size());
    }
}
