package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class PuzzleBookTest {
    @Test
    void onlyTheLineOfThisRoomCounts() {
        List<String> tab = List.of("Puzzles: (3)", " Ice Fill: [✔] (Ana)", " Ice Path: [✦]", " Higher Or Lower: [✖] (Bia)", " ???: [✦]");
        assertEquals('✔', PuzzleBook.state("Ice-Path", tab));
        assertEquals('✦', PuzzleBook.state("Ice-Silverfish-Room", tab), "resolver o de outra sala não apaga este");
        assertEquals('✖', PuzzleBook.state("Blaze-Room-1-High", tab));
        assertEquals(0, PuzzleBook.state("Trivia-Room", tab));
    }

    @Test
    void theBoxesOfTheEightRooms() {
        assertEquals(4, PuzzleBook.boxes("100000111101111011101110001110111010000000").length);
        assertNull(PuzzleBook.boxes("000000000000000000000000000000000000000000"));
    }

    /** Todos os pares conhecidos passam pelo creeper; sem a lanterna de baixo, a de cima ficaria com o par errado. */
    @Test
    void everyBeamGoesThroughTheCreeper() {
        for (int[] b : PuzzleBook.BEAMS) {
            double off = Boards.away(new double[] {15.5, 75.75, 15.5}, new int[] {b[0], b[1], b[2]}, new int[] {b[3], b[4], b[5]});
            assertTrue(off < 2, b[0] + ", " + b[1] + ", " + b[2] + " passa a " + off);
        }
    }
}
