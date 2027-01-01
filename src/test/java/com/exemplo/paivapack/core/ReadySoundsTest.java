package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReadySoundsTest {
    @Test
    void theModsSoundsAreCleanAndShort() {
        for (Synth s : Synth.values()) {
            short[] made = s.make();
            assertTrue(made.length > Synth.RATE / 4 && made.length < Synth.RATE * 3, s + ": " + made.length);
            int most = 0;
            long loud = 0;
            for (short v : made) {
                most = Math.max(most, Math.abs(v));
                if (Math.abs(v) > 300) loud++;
            }
            assertEquals(26214, most, 2, s + " estoura ou é baixo");
            assertTrue(loud > made.length / 5, s + " é quase só silêncio");
            assertTrue(Math.abs(made[0]) < 800 && Math.abs(made[made.length - 1]) < 800, s + " dá um estalo");
            assertArrayEquals(made, s.make(), s + " muda de uma vez para outra");
        }
    }

    @Test
    void everyReadySoundHasANameAndCanBeKept() {
        List<String> all = ReadySounds.all(List.of("Ronaldo!.wav", "Eu não ogro.ogg"));
        assertEquals("arquivo:Ronaldo!.wav", all.getFirst());
        assertEquals("Eu não ogro", ReadySounds.label(all.get(1)));
        assertEquals(all.size(), new HashSet<>(all).size());
        for (String id : all) {
            assertNotNull(ReadySounds.label(id), id);
            OwnSound.Pick p = new OwnSound.Pick();
            p.sound = id;
            assertEquals(id, p.fix(OwnSound.CAP).sound, "a escolha se perderia ao abrir o jogo de novo");
        }
        assertNull(ReadySounds.label("minecraft:block.stone.break"));
        assertNull(Synth.of("paivasky:nada"));
    }

    @Test
    void aFileNameNeverLeavesTheFolder() {
        for (String bad : new String[] {"arquivo:../config.wav", "arquivo:C:\\a.wav", "arquivo:a.exe", "arquivo:a.mp3", "arquivo:a\n.wav", "a.wav", "arquivo:" + "a".repeat(200) + ".wav"}) assertFalse(ReadySounds.file(bad), bad);
        assertTrue(ReadySounds.file("arquivo:Hãhã eu não comi ninguém.WAV"));
    }
}
