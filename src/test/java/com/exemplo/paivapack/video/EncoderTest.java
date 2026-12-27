package com.exemplo.paivapack.video;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.ClipRing.Frame;
import com.exemplo.paivapack.core.Mp4;
import com.exemplo.paivapack.core.Yuv;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Usa o codificador de verdade do Windows. */
class EncoderTest {
    @Test
    void gravaAbreERecorta(@TempDir Path dir) throws Exception {
        Assumptions.assumeTrue(Com.windows());
        int w = 848;
        int h = 480;
        List<Frame> frames = new ArrayList<>();
        byte[] sps;
        byte[] pps;
        try (Encoder e = new Encoder(w, h, 20, 2_000_000)) {
            byte[] nv = new byte[Yuv.size(w, h)];
            for (int i = 0; i < 100; i++) {
                java.util.Arrays.fill(nv, 0, w * h, (byte) (40 + 2 * i));
                java.util.Arrays.fill(nv, w * h, nv.length, (byte) 128);
                e.add(nv, 7_000_000L + i * 50, frames::add);
            }
            e.drain(frames::add);
            sps = e.sps;
            pps = e.pps;
        }
        assertEquals(100, frames.size(), "todo quadro que entra sai");
        assertNotNull(sps);
        assertNotNull(pps);
        for (int i = 0; i < 100; i++) assertEquals(7_000_000L + i * 50, frames.get(i).at(), "na ordem e com o instante certo");
        assertTrue(frames.getFirst().key());
        assertTrue(frames.stream().filter(Frame::key).count() >= 5, "uma entrada por segundo: " + frames.stream().filter(Frame::key).count());
        Mp4.Clip clip = new Mp4.Clip(w, h, sps, pps, frames.stream().map(f -> new Mp4.Sample(f.data(), f.at() - 7_000_000L, f.key())).toList(), 5000);
        Path file = dir.resolve("clipe com espaço e ção.mp4");
        Files.write(file, Mp4.write(clip));
        Reader.Seen seen = Reader.read(file, 2500);
        assertEquals(100, seen.frames());
        assertEquals(4950, seen.last(), 2);
        assertEquals(w, seen.width());
        assertEquals(h, seen.height());
        assertEquals(40 + 2 * 50, seen.still()[w * h / 2] & 255, 3, "a foto é a do momento");

        Files.write(file, Mp4.write(Mp4.read(file).trim(1200, 3000)));
        seen = Reader.read(file, 0);
        assertEquals(40, seen.frames(), "de 1 s a 3 s");
        assertEquals(40 + 2 * 20, seen.still()[w * h / 2] & 255, 3);

        byte[] raw = Files.readAllBytes(file);
        java.util.Arrays.fill(raw, 60, 400, (byte) 7);
        Files.write(file, raw);
        assertThrows(Com.Refused.class, () -> Reader.read(file, 0), "um arquivo estragado não passa");
    }

    @Test
    void tamanhoImpossivelNaoDerruba() {
        Assumptions.assumeTrue(Com.windows());
        assertThrows(Com.Refused.class, () -> new Encoder(3, 3, 30, 1000).close());
    }
}
