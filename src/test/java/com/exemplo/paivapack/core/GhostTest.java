package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GhostTest {
    /** Anda meio bloco por tique e pega um secret a cada {@code every} tiques. */
    private static Ghost walk(int every, int total) {
        Ghost.Tape tape = new Ghost.Tape(total);
        for (int i = 0; i <= every * total; i++) {
            tape.step(i * 0.5, 70, 3);
            if (i > 0 && i % every == 0) tape.found(i / every);
        }
        return tape.finish();
    }

    @Test
    void itIsWhereThePlayerWas() {
        Ghost g = walk(20, 3);
        assertEquals(60, g.ticks());
        assertArrayEquals(new double[] {5, 70, 3}, g.at(10), 0.05);
        assertArrayEquals(new double[] {5.25, 70, 3}, g.at(10.5), 0.05);
        assertNull(g.at(61));
    }

    @Test
    void aTeleportIsNotAWalk() {
        Ghost.Tape tape = new Ghost.Tape(1);
        for (int i = 0; i <= 8; i++) tape.step(i < 4 ? 0 : 30, 70, 0);
        tape.found(1);
        assertEquals(0, tape.finish().at(3.9)[0]);
        assertEquals(30, tape.finish().at(4)[0]);
    }

    @Test
    void itTellsHowFarBehind() {
        Ghost g = walk(20, 3);
        assertEquals(5, g.behind(1, 25));
        assertEquals(-10, g.behind(2, 30));
    }

    @Test
    void onlyAFullRoomCounts() {
        Ghost.Tape tape = new Ghost.Tape(2);
        tape.step(0, 0, 0);
        assertTrue(tape.found(1));
        assertFalse(tape.found(1));
        assertNull(tape.finish());
        assertTrue(tape.found(2));
        assertNotNull(tape.finish());
    }

    @Test
    void theFasterOneStays() {
        assertTrue(walk(10, 3).beats(walk(20, 3)));
        assertFalse(walk(20, 3).beats(walk(10, 3)));
        assertTrue(walk(20, 3).beats(null));
        assertTrue(walk(20, 4).beats(walk(10, 3)));
    }

    @Test
    void tooLongIsNotARace() {
        Ghost.Tape tape = new Ghost.Tape(1);
        for (int i = 0; i <= Ghost.LONGEST; i++) assertTrue(tape.step(120, 200, 120));
        assertFalse(tape.step(1, 1, 1));
    }

    @Test
    void itComesBackFromTheFile(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("a/Altar-6.passagem");
        assertNull(Ghost.load(file));
        walk(20, 3).save(file);
        Ghost g = Ghost.load(file);
        assertEquals(60, g.ticks());
        assertEquals(3, g.secrets());
        assertArrayEquals(new double[] {5, 70, 3}, g.at(10), 0.05);
        Files.write(file, new byte[] {1, 2, 3});
        assertNull(Ghost.load(file));
    }
}
