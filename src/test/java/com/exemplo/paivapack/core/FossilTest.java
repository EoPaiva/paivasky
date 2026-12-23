package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.Fossil.Tile;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class FossilTest {
    private static Tile[] board(int... bones) {
        Tile[] all = new Tile[54];
        Arrays.fill(all, Tile.UNKNOWN);
        for (int b : bones) all[b] = Tile.BONE;
        return all;
    }

    @Test
    void theMiddleIsTheBestStart() {
        var guess = Fossil.solve(board(), -1);
        assertEquals(287, guess.possible());
        assertNull(guess.name());
        assertEquals(8, guess.left());
        int best = 0;
        for (int i = 0; i < 54; i++) if (guess.chance()[i] > guess.chance()[best]) best = i;
        assertTrue(best / 9 >= 1 && best / 9 <= 4 && best % 9 >= 2 && best % 9 <= 6);
    }

    @Test
    void thePercentageNamesTheFossil() {
        assertEquals("Tusk", Fossil.solve(board(22), 12.5).name());
        assertEquals("Webbed", Fossil.solve(board(22), 10).name());
        assertNull(Fossil.solve(board(22), 7.7).name()); // Claw ou Footprint
    }

    @Test
    void knownPiecesNarrowItDown() {
        // Webbed no canto de cima, à esquerda: ...#... / #..#..# / .#.#.#. / ..###..
        Tile[] tiles = board(3, 9, 12, 15, 19, 21, 23, 29, 30);
        var guess = Fossil.solve(tiles, 90);
        assertEquals(1, guess.possible());
        assertEquals(1, guess.left());
        assertEquals(1, guess.chance()[31]);
        tiles[31] = Tile.EMPTY;
        assertEquals(0, Fossil.solve(tiles, 90).possible());
    }
}
