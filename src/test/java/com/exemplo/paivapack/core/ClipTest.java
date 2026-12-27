package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.ClipPlan.Cut;
import com.exemplo.paivapack.core.ClipRing.Frame;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ClipTest {
    private static ClipPlan plan() { return new ClipPlan(15_000, 5_000, 60_000); }

    /** H02: aos 40 s e aos 42 s, um vídeo só de 25 a 47 s com duas marcas. */
    @Test
    void doisEventosUmVideo() {
        ClipPlan p = plan();
        p.mark("a", 40_000);
        assertEquals(25_000, p.since(41_000));
        p.mark("b", 42_000);
        assertNull(p.due(46_999));
        assertEquals(new Cut(25_000, 47_000, Map.of("a", 40_000L, "b", 42_000L), true), p.due(47_000));
        assertNull(p.due(99_000));
        assertEquals(84_000, p.since(99_000));
    }

    @Test
    void umEventoSozinho() {
        ClipPlan p = plan();
        p.mark("a", 40_000);
        p.mark("a", 41_000);
        assertEquals(new Cut(25_000, 45_000, Map.of("a", 40_000L), true), p.due(45_000));
    }

    @Test
    void sequenciaTemLimite() {
        ClipPlan p = plan();
        for (int i = 0; i < 12; i++) p.mark("m" + i, 40_000 + i * 6000L);
        Cut first = p.due(200_000);
        Cut second = p.due(200_000);
        assertTrue(first.to() - first.from() <= 60_000, "passou do limite: " + first);
        assertNotNull(second);
        assertEquals(12, first.marks().size() + second.marks().size());
        assertTrue(second.from() <= second.marks().values().iterator().next() - 15_000, "o segundo também tem os segundos de antes");
    }

    @Test
    void parouNoMeio() {
        ClipPlan p = plan();
        p.mark("a", 40_000);
        assertEquals(List.of(new Cut(25_000, 41_500, Map.of("a", 40_000L), false)), p.stop(41_500));
        assertFalse(p.busy());
    }

    private static ClipRing filled(int seconds, long most) {
        ClipRing r = new ClipRing(most);
        for (int i = 0; i < seconds * 30; i++) r.add(new Frame(new byte[100], i * 100L / 3, i % 30 == 0), i * 100L / 3 - 15_000);
        return r;
    }

    @Test
    void guardaSoOsUltimosSegundos() {
        ClipRing r = filled(60, 1 << 20);
        assertTrue(r.last() - r.first() >= 15_000, "faltou começo: " + (r.last() - r.first()));
        assertTrue(r.last() - r.first() <= 16_100, "sobrou começo: " + (r.last() - r.first()));
        List<Frame> cut = r.cut(50_500, 55_000);
        assertTrue(cut.getFirst().key());
        assertEquals(50_000, cut.getFirst().at(), "começa na entrada logo antes");
        assertTrue(cut.getLast().at() <= 55_000);
    }

    @Test
    void nuncaPassaDaMemoria() {
        ClipRing r = filled(60, 20_000);
        assertTrue(r.bytes() <= 20_000);
        assertTrue(r.cut(0, 99_999).getFirst().key(), "o que sobra ainda abre");
        r.clear();
        assertEquals(0, r.bytes());
        assertEquals(-1, r.first());
        assertTrue(r.cut(0, 99_999).isEmpty());
        r.add(new Frame(new byte[5], 1, false), 0);
        assertEquals(-1, r.first(), "sem entrada não serve");
    }

    private static Mp4.Clip clip(int frames) {
        List<Mp4.Sample> all = new ArrayList<>();
        for (int i = 0; i < frames; i++) all.add(new Mp4.Sample(new byte[] {0, 0, 0, 2, (byte) 0x65, (byte) i}, i * 40L, i % 10 == 0));
        return new Mp4.Clip(1280, 720, new byte[] {0x67, 77, 0, 31, 9}, new byte[] {0x68, 1, 2}, all, frames * 40L);
    }

    private static void same(Mp4.Clip a, Mp4.Clip b) {
        assertEquals(a.length(), b.length());
        assertEquals(a.width(), b.width());
        assertEquals(a.height(), b.height());
        assertArrayEquals(a.sps(), b.sps());
        assertArrayEquals(a.pps(), b.pps());
        assertEquals(a.samples().size(), b.samples().size());
        for (int i = 0; i < a.samples().size(); i++) {
            assertArrayEquals(a.samples().get(i).data(), b.samples().get(i).data());
            assertEquals(a.samples().get(i).start(), b.samples().get(i).start());
            assertEquals(a.samples().get(i).key(), b.samples().get(i).key());
        }
    }

    @Test
    void mp4VaiEVolta(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("a.mp4");
        Files.write(file, Mp4.write(clip(50)));
        same(clip(50), Mp4.read(file));
        byte[] raw = Files.readAllBytes(file);
        Files.write(file, Arrays.copyOf(raw, raw.length - 40));
        assertThrows(IOException.class, () -> Mp4.read(file), "cortado no fim");
        Files.write(file, new byte[] {1, 2, 3});
        assertThrows(IOException.class, () -> Mp4.read(file));
    }

    @Test
    void recorteComecaEmUmaEntrada() {
        Mp4.Clip cut = clip(50).trim(900, 1500);
        assertEquals(700, cut.length(), "de 800, a entrada antes de 900, até 1500");
        assertTrue(cut.samples().getFirst().key());
        assertEquals(0, cut.samples().getFirst().start());
        assertEquals(18, cut.samples().size());
        assertEquals(2000, clip(50).trim(0, 99_999).length());
        assertNull(new Mp4.Clip(2, 2, new byte[4], new byte[1], List.of(), 0).trim(0, 10));
    }

    @Test
    void separaOQuadro() {
        byte[] raw = {0, 0, 0, 1, 0x67, 5, 0, 0, 0, 1, 0x68, 6, 0, 0, 1, 0x65, 7, 8};
        List<byte[]> parts = Mp4.parts(raw);
        assertEquals(List.of(7, 8, 5), parts.stream().map(Mp4::type).toList());
        assertArrayEquals(new byte[] {0x67, 5}, parts.getFirst());
        assertArrayEquals(new byte[] {0, 0, 0, 3, 0x65, 7, 8}, Mp4.pack(raw), "os cabeçalhos vão à parte");
    }

    @Test
    void coresDoVideo() {
        // Duas linhas: em cima branco, embaixo preto. A placa entrega a de baixo primeiro.
        byte[] rgba = new byte[2 * 2 * 4];
        Arrays.fill(rgba, 8, 16, (byte) 255);
        byte[] out = new byte[Yuv.size(2, 2)];
        Yuv.from(rgba, 2, 2, out);
        assertEquals(Set.of(235, 236), Set.of(out[0] & 255, 236), "branco em cima");
        assertEquals(16, out[2] & 255, "preto embaixo");
        assertEquals(128, out[4] & 255, 1);
        byte[] red = new byte[16];
        for (int i = 0; i < 16; i += 4) red[i] = (byte) 255;
        Yuv.from(red, 2, 2, out);
        assertEquals(63, out[0] & 255, 1);
        assertEquals(102, out[4] & 255, 1);
        assertEquals(240, out[5] & 255, 1);
    }
}
