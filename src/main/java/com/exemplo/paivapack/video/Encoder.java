package com.exemplo.paivapack.video;

import static com.exemplo.paivapack.video.Com.NONE;
import static com.exemplo.paivapack.video.Com.call;
import static com.exemplo.paivapack.video.Com.ok;
import static com.exemplo.paivapack.video.Com.release;
import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_BYTE;
import static java.lang.foreign.ValueLayout.JAVA_INT;
import static java.lang.foreign.ValueLayout.JAVA_LONG;

import com.exemplo.paivapack.core.ClipRing.Frame;
import com.exemplo.paivapack.core.Mp4;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.util.function.Consumer;

/** Comprime os quadros em H.264 com o codificador do Windows. Uma thread só: quem abre é quem usa e fecha. */
final class Encoder implements AutoCloseable {
    private static final int MORE_INPUT = 0xC00D6D72;
    private static final int KEEP_ALIVE = 1 << 20;

    final int width;
    final int height;
    private final Arena arena = Arena.ofConfined();
    private final MemorySegment out = arena.allocate(ADDRESS);
    private final MemorySegment lock = arena.allocate(ADDRESS);
    private final MemorySegment number = arena.allocate(JAVA_LONG);
    private final MemorySegment status = arena.allocate(JAVA_INT);
    private final MemorySegment slot = arena.allocate(32, 8);
    private final long step;
    private final MemorySegment value = arena.allocate(24, 8);
    private MemorySegment transform;
    private MemorySegment api;
    private long entered = Long.MIN_VALUE / 2;
    private final int room;
    byte[] sps;
    byte[] pps;

    Encoder(int width, int height, int fps, int bits) throws Com.Refused {
        this.width = width;
        this.height = height;
        step = 10_000_000L / fps;
        Com.start();
        try {
            ok(Com.function("ole32", "CoCreateInstance", Com.id("6ca50344-051a-4ded-9779-a43305165e35"), NONE, 1, Com.id("bf94c121-5b05-4e6f-8000-ba598961414d"), out), "Codificador H.264");
            transform = out.get(ADDRESS, 0);
            for (int side = 0; side < 2; side++) {
                MemorySegment t = Com.type(out, side == 0 ? Com.H264 : Com.NV12);
                call(t, 22, Com.SIZE, (long) width << 32 | height);
                call(t, 22, Com.id("c459a2e8-3d2c-4e44-b132-fee5156c7bb0"), (long) fps << 32 | 1); // quadros por segundo
                call(t, 21, Com.id("e2724bb8-e676-4806-b4b2-a8d6efb44ccd"), 2); // quadro inteiro
                if (side == 0) {
                    call(t, 21, Com.id("20332624-fb0d-4d9e-bd0d-cbf6786c102e"), bits);
                    call(t, 21, Com.id("ad76a80b-2d5c-4e0b-b375-64e520137036"), 66); // perfil simples: os quadros saem na ordem em que entram
                }
                int code = call(transform, side == 0 ? 16 : 15, 0, t, 0);
                release(t);
                ok(code, side == 0 ? "SetOutputType" : "SetInputType");
            }
            if (call(transform, 0, Com.id("901db4c7-31ce-41a2-85dc-8fa0bf41b8da"), out) >= 0) api = out.get(ADDRESS, 0);
            MemorySegment info = arena.allocate(12, 4);
            ok(call(transform, 7, 0, info), "GetOutputStreamInfo");
            room = Math.max(KEEP_ALIVE, info.get(JAVA_INT, 4));
            call(transform, 23, 0x10000000, 0L);
            call(transform, 23, 0x10000003, 0L);
        } catch (Com.Refused | RuntimeException e) {
            close();
            throw e;
        }
    }

    /** Pede que o próximo quadro seja uma entrada, para o vídeo poder começar perto de qualquer ponto. */
    private void entry() {
        if (api == null) return;
        value.set(ValueLayout.JAVA_SHORT, 0, (short) 19); // um inteiro sem sinal
        value.set(JAVA_INT, 8, 1);
        call(api, 9, Com.id("398c1b98-8353-475a-9ef2-8f265d260345"), value);
    }

    private MemorySegment sample(int size) throws Com.Refused {
        ok(Com.function("mfplat", "MFCreateMemoryBuffer", size, out), "MFCreateMemoryBuffer");
        MemorySegment buffer = out.get(ADDRESS, 0);
        int code = Com.function("mfplat", "MFCreateSample", out);
        if (code < 0) release(buffer);
        ok(code, "MFCreateSample");
        MemorySegment s = out.get(ADDRESS, 0);
        call(s, 42, buffer);
        release(buffer); // a amostra segura
        return s;
    }

    private MemorySegment buffer(MemorySegment sample) throws Com.Refused {
        ok(call(sample, 40, 0, out), "GetBufferByIndex");
        return out.get(ADDRESS, 0);
    }

    /** @param at milissegundos @param to recebe o que ficou pronto, que pode ser de quadros anteriores */
    void add(byte[] nv12, long at, Consumer<Frame> to) throws Com.Refused {
        if (at - entered >= 1000) {
            entry();
            entered = at;
        }
        MemorySegment s = sample(nv12.length);
        try {
            MemorySegment b = buffer(s);
            ok(call(b, 3, lock, NONE, NONE), "Lock");
            MemorySegment.copy(nv12, 0, lock.get(ADDRESS, 0).reinterpret(nv12.length), JAVA_BYTE, 0, nv12.length);
            call(b, 4);
            call(b, 6, nv12.length);
            release(b);
            call(s, 36, at * 10_000);
            call(s, 38, step);
            ok(call(transform, 24, 0, s, 0), "ProcessInput");
        } finally {
            release(s);
        }
        pull(to);
    }

    /** Entrega o que ainda está dentro. Depois disto o codificador aceita quadros novos. */
    void drain(Consumer<Frame> to) throws Com.Refused {
        call(transform, 23, 1, 0L);
        pull(to);
    }

    private void pull(Consumer<Frame> to) throws Com.Refused {
        while (true) {
            MemorySegment s = sample(room);
            try {
                slot.fill((byte) 0);
                slot.set(ADDRESS, 8, s);
                int code = call(transform, 25, 0, 1, slot, status);
                if (code == MORE_INPUT) return;
                ok(code, "ProcessOutput");
                call(s, 35, number);
                long at = number.get(JAVA_LONG, 0) / 10_000;
                MemorySegment b = buffer(s);
                ok(call(b, 3, lock, NONE, status), "Lock");
                byte[] raw = lock.get(ADDRESS, 0).reinterpret(status.get(JAVA_INT, 0)).toArray(JAVA_BYTE);
                call(b, 4);
                release(b);
                boolean key = false;
                for (byte[] p : Mp4.parts(raw)) switch (Mp4.type(p)) {
                    case 5 -> key = true;
                    case 7 -> sps = p;
                    case 8 -> pps = p;
                    default -> { }
                }
                byte[] data = Mp4.pack(raw);
                if (data.length > 0) to.accept(new Frame(data, at, key));
            } finally {
                release(s);
            }
        }
    }

    @Override
    public void close() {
        release(api);
        release(transform);
        api = transform = null;
        Com.stop();
        arena.close();
    }
}
