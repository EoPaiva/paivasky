package com.exemplo.paivapack.video;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_BYTE;
import static java.lang.foreign.ValueLayout.JAVA_INT;
import static java.lang.foreign.ValueLayout.JAVA_INT_UNALIGNED;
import static java.lang.foreign.ValueLayout.JAVA_LONG;
import static java.lang.foreign.ValueLayout.JAVA_SHORT_UNALIGNED;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodType;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** O mínimo para falar com o codificador e o leitor de vídeo que já vêm no Windows. Nada é baixado nem executado à parte. */
final class Com {
    /** O Windows recusou, ou este computador não tem o que o vídeo precisa. */
    static final class Refused extends Exception {
        final int code;

        Refused(String what, int code) {
            super(what + " 0x" + Integer.toHexString(code));
            this.code = code;
        }
    }

    private static final Arena FOREVER = Arena.global();
    private static final Linker LINKER = Linker.nativeLinker();
    private static final Map<String, MethodHandle> functions = new ConcurrentHashMap<>();
    private static final Map<FunctionDescriptor, MethodHandle> shapes = new ConcurrentHashMap<>();
    private static final Map<String, MemorySegment> ids = new ConcurrentHashMap<>();

    static final MemorySegment NONE = MemorySegment.NULL;
    static final MemorySegment MAJOR = id("48eba18e-f8c9-4687-bf11-0a74c9f96a8f");
    static final MemorySegment SUBTYPE = id("f7e34c9a-42e8-4714-b74b-cb29d72c35e5");
    static final MemorySegment SIZE = id("1652c33d-d6b2-4012-b834-72030849a37d");
    static final MemorySegment VIDEO = id("73646976-0000-0010-8000-00aa00389b71");
    static final MemorySegment H264 = id("34363248-0000-0010-8000-00aa00389b71");
    static final MemorySegment NV12 = id("3231564e-0000-0010-8000-00aa00389b71");

    private Com() { }

    static boolean windows() { return System.getProperty("os.name", "").startsWith("Windows") && System.getProperty("os.arch", "").equals("amd64"); }

    static MemorySegment id(String text) {
        return ids.computeIfAbsent(text, t -> {
            String h = t.replace("-", "");
            MemorySegment s = FOREVER.allocate(16, 8);
            s.set(JAVA_INT_UNALIGNED, 0, (int) Long.parseLong(h.substring(0, 8), 16));
            s.set(JAVA_SHORT_UNALIGNED, 4, (short) Integer.parseInt(h.substring(8, 12), 16));
            s.set(JAVA_SHORT_UNALIGNED, 6, (short) Integer.parseInt(h.substring(12, 16), 16));
            for (int i = 0; i < 8; i++) s.set(JAVA_BYTE, 8 + i, (byte) Integer.parseInt(h.substring(16 + 2 * i, 18 + 2 * i), 16));
            return s;
        });
    }

    private static MemoryLayout layout(Object arg) { return arg instanceof Integer ? JAVA_INT : arg instanceof Long ? JAVA_LONG : ADDRESS; }

    private static int run(MethodHandle handle, Object[] args) {
        try {
            return (int) handle.invokeWithArguments(args);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }

    /** Uma função de uma biblioteca do Windows. */
    static int function(String library, String name, Object... args) throws Refused {
        MethodHandle f = functions.get(name);
        if (f == null) {
            MemoryLayout[] in = new MemoryLayout[args.length];
            for (int i = 0; i < in.length; i++) in[i] = layout(args[i]);
            MemorySegment at;
            try {
                at = SymbolLookup.libraryLookup(library, FOREVER).find(name).orElse(null);
            } catch (IllegalArgumentException e) {
                at = null; // um Windows sem os recursos de mídia
            }
            if (at == null) throw new Refused(library + " " + name, 0);
            functions.put(name, f = LINKER.downcallHandle(at, FunctionDescriptor.of(JAVA_INT, in)));
        }
        return run(f, args);
    }

    /** O método de número "slot" de um objeto. */
    static int call(MemorySegment object, int slot, Object... args) {
        MemoryLayout[] in = new MemoryLayout[args.length + 1];
        in[0] = ADDRESS;
        for (int i = 0; i < args.length; i++) in[i + 1] = layout(args[i]);
        MethodHandle shape = shapes.computeIfAbsent(FunctionDescriptor.of(JAVA_INT, in), d -> LINKER.downcallHandle(d)
                .asSpreader(Object[].class, d.argumentLayouts().size() + 1).asType(MethodType.methodType(int.class, Object[].class)));
        Object[] all = new Object[args.length + 2];
        all[0] = object.reinterpret(8).get(ADDRESS, 0).reinterpret(8L * (slot + 1)).get(ADDRESS, 8L * slot);
        all[1] = object;
        System.arraycopy(args, 0, all, 2, args.length);
        try {
            return (int) shape.invokeExact(all);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }

    static void ok(int code, String what) throws Refused { if (code < 0) throw new Refused(what, code); }

    static void release(MemorySegment object) { if (object != null && object.address() != 0) call(object, 2); }

    /** Prepara a thread de agora. Cada "start" pede um "stop" na mesma thread. */
    static void start() throws Refused {
        ok(function("ole32", "CoInitializeEx", NONE, 0), "CoInitializeEx");
        int code = function("mfplat", "MFStartup", 0x00020070, 1);
        if (code >= 0) return;
        stopCom();
        throw new Refused("MFStartup", code);
    }

    static void stop() {
        try {
            function("mfplat", "MFShutdown");
        } catch (Refused e) {
            // sem a biblioteca não há o que fechar
        }
        stopCom();
    }

    private static void stopCom() {
        try {
            function("ole32", "CoUninitialize");
        } catch (Refused e) {
            // idem
        }
    }

    /** Uma descrição de vídeo nova. Quem pede solta. */
    static MemorySegment type(MemorySegment out, MemorySegment format) throws Refused {
        ok(function("mfplat", "MFCreateMediaType", out), "MFCreateMediaType");
        MemorySegment t = out.get(ADDRESS, 0);
        call(t, 24, MAJOR, VIDEO);
        call(t, 24, SUBTYPE, format);
        return t;
    }
}
