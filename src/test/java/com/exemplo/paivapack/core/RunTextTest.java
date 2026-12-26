package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class RunTextTest {
    @Test void ragnarock() {
        assertTrue(RunText.ragnarockLost("Ragnarock was cancelled due to taking damage!"));
        assertFalse(RunText.ragnarockLost("Ana: Ragnarock was cancelled due to taking damage!"));
        assertEquals(263, RunText.ragnarock(List.of("Gear Score: 900", "Strength: +175 (+50)", "Ability: Ragnarock")));
        assertEquals(0, RunText.ragnarock(List.of("Damage: +100")));
    }

    @Test void entering() {
        assertTrue(RunText.entered("-----------------------------\n[MVP+] Ana entered The Catacombs, Floor VII!\n-----------------------------"));
        assertTrue(RunText.entered("[MVP+] Ana entered MM The Catacombs, Floor V!"));
        assertTrue(RunText.entered("Ana entered The Catacombs, Entrance!"));
        assertFalse(RunText.entered("Party > Ana: I entered The Catacombs, Floor VII!"));
        assertFalse(RunText.entered("Ana entered the lobby"));
    }

    @Test void puzzlesAndKicks() {
        assertEquals("Ana_1", DungeonText.failed("PUZZLE FAIL! Ana_1 killed a Blaze in the wrong order! Yikes!"));
        assertEquals("Bia", DungeonText.failed("[STATUE] Oruo the Omniscient: Bia chose the wrong answer! I shall never forget this moment of misrememberance."));
        assertNull(DungeonText.failed("PUZZLE SOLVED! Ana wasn't fooled by Benson! Good job!"));
        assertNull(DungeonText.failed("[STATUE] Oruo the Omniscient: Ana answered Question #1 correctly!"), "acertar não é errar");
        assertNull(DungeonText.failed("[STATUE] Oruo the Omniscient: Ana answered the final question correctly!"));
        assertNull(DungeonText.note("[STATUE] Oruo the Omniscient: Ana answered Question #2 correctly!"));
        assertTrue(RunText.kicked("You were kicked while joining that server!"));
        assertFalse(RunText.kicked("Ana: You were kicked while joining that server!"));
        assertTrue(RunText.over("                             > EXTRA STATS <"));
        assertFalse(RunText.over("Ana: > EXTRA STATS <"));
    }

    @Test void beamIsOneStraightLine() {
        BeamLine beam = new BeamLine(0, 60, 0, 5);
        for (int i = 1; i < 6; i++) assertTrue(beam.add(i * 0.5, 60, 0));
        assertTrue(beam.shown());
        assertTrue(beam.add(2.5, 60, 0), "o servidor manda o mesmo ponto duas vezes");
        assertFalse(beam.add(2.5, 60.5, 0), "mudou de direção");
        assertFalse(beam.add(9, 60, 0), "longe demais");
        assertEquals(2.5, beam.to[0]);
    }
}
