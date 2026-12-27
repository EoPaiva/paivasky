package com.exemplo.paivapack.video;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ClipsTest {
    @TempDir
    Path folder;

    private void put(String name, int bytes) throws IOException {
        Files.write(folder.resolve(name + ".mp4"), new byte[bytes]);
        Files.write(folder.resolve(name + ".png"), new byte[1]);
    }

    @Test
    void cheioSemLimpezaNaoApagaNada() throws IOException {
        put("a", 600);
        put("b", 300);
        List<String> gone = new ArrayList<>();
        assertTrue(Clips.fits(folder, 100, 1000, false, Set.of(), gone::add));
        assertFalse(Clips.fits(folder, 101, 1000, false, Set.of(), gone::add));
        assertTrue(gone.isEmpty());
        assertTrue(Files.exists(folder.resolve("a.mp4")));
    }

    @Test
    void aLimpezaComecaPelosAntigosEPulaFavoritos() throws IOException {
        put("2026-01-01", 300);
        put("2026-01-02", 300);
        put("2026-01-03", 300);
        List<String> gone = new ArrayList<>();
        assertTrue(Clips.fits(folder, 300, 1000, true, Set.of("2026-01-01.mp4"), gone::add));
        assertEquals(List.of("2026-01-02.mp4"), gone);
        assertFalse(Files.exists(folder.resolve("2026-01-02.png")), "a foto vai junto");
        assertTrue(Files.exists(folder.resolve("2026-01-01.mp4")));
    }

    @Test
    void favoritosEnchendoTudoNaoCustamOsOutros() throws IOException {
        put("a", 800);
        put("b", 100);
        List<String> gone = new ArrayList<>();
        assertFalse(Clips.fits(folder, 300, 1000, true, Set.of("a.mp4"), gone::add));
        assertTrue(gone.isEmpty(), "apagar não resolveria, então nada sai");
        assertTrue(Files.exists(folder.resolve("b.mp4")));
    }

    @Test
    void arquivosQueNaoSaoVideosFicam() throws IOException {
        Files.write(folder.resolve("anotacao.txt"), new byte[5000]);
        put("a", 900);
        assertTrue(Clips.fits(folder, 200, 1000, true, Set.of(), n -> { }));
        assertTrue(Files.exists(folder.resolve("anotacao.txt")));
    }
}
