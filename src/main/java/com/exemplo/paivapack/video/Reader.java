package com.exemplo.paivapack.video;

import static com.exemplo.paivapack.video.Com.NONE;
import static com.exemplo.paivapack.video.Com.call;
import static com.exemplo.paivapack.video.Com.ok;
import static com.exemplo.paivapack.video.Com.release;
import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_BYTE;
import static java.lang.foreign.ValueLayout.JAVA_INT;
import static java.lang.foreign.ValueLayout.JAVA_LONG;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

/** Abre o vídeo pronto do começo ao fim, como um player abriria, antes de ele aparecer na galeria. */
final class Reader {
    private static final int VIDEO = 0xFFFFFFFC;

    /** @param last o instante do último quadro, em milissegundos @param still o quadro mais perto do momento, em NV12 */
    record Seen(int frames, long last, int width, int height, byte[] still) { }

    private Reader() { }

    static Seen read(Path file, long mark) throws Com.Refused {
        Com.start();
        MemorySegment reader = NONE;
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment out = arena.allocate(ADDRESS);
            MemorySegment name = arena.allocateFrom(file.toAbsolutePath().toString(), StandardCharsets.UTF_16LE);
            ok(Com.function("mfreadwrite", "MFCreateSourceReaderFromURL", name, NONE, out), "Abrir o vídeo");
            reader = out.get(ADDRESS, 0);
            MemorySegment want = Com.type(out, Com.NV12);
            int code = call(reader, 7, VIDEO, NONE, want);
            release(want);
            ok(code, "Decodificar o vídeo");
            ok(call(reader, 6, VIDEO, out), "GetCurrentMediaType");
            MemorySegment type = out.get(ADDRESS, 0);
            MemorySegment number = arena.allocate(JAVA_LONG);
            call(type, 8, Com.SIZE, number);
            release(type);
            int width = (int) (number.get(JAVA_LONG, 0) >>> 32);
            int height = (int) number.get(JAVA_LONG, 0);
            int size = width * height * 3 / 2;
            MemorySegment flags = arena.allocate(JAVA_INT);
            MemorySegment index = arena.allocate(JAVA_INT);
            MemorySegment lock = arena.allocate(ADDRESS);
            MemorySegment length = arena.allocate(JAVA_INT);
            int frames = 0;
            long last = 0;
            byte[] still = null;
            while (true) {
                out.set(ADDRESS, 0, NONE);
                ok(call(reader, 9, VIDEO, 0, index, flags, number, out), "ReadSample");
                int said = flags.get(JAVA_INT, 0);
                MemorySegment s = out.get(ADDRESS, 0);
                if (s.address() != 0) try {
                    frames++;
                    last = number.get(JAVA_LONG, 0) / 10_000;
                    if (still == null || last <= mark) {
                        ok(call(s, 41, out), "ConvertToContiguousBuffer");
                        MemorySegment b = out.get(ADDRESS, 0);
                        ok(call(b, 3, lock, NONE, length), "Lock");
                        if (length.get(JAVA_INT, 0) >= size) {
                            if (still == null) still = new byte[size];
                            MemorySegment.copy(lock.get(ADDRESS, 0).reinterpret(size), JAVA_BYTE, 0, still, 0, size);
                        }
                        call(b, 4);
                        release(b);
                    }
                } finally {
                    release(s);
                }
                if ((said & 1) != 0) throw new Com.Refused("O vídeo tem um erro no meio", said);
                if ((said & 2) != 0) return new Seen(frames, last, width, height, still);
            }
        } finally {
            release(reader);
            Com.stop();
        }
    }
}
