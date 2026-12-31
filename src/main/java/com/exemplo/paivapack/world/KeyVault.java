package com.exemplo.paivapack.world;

import com.sun.jna.Memory;
import com.sun.jna.Native;
import com.sun.jna.Platform;
import com.sun.jna.Pointer;
import com.sun.jna.Structure;
import com.sun.jna.WString;
import com.sun.jna.ptr.PointerByReference;
import com.sun.jna.win32.StdCallLibrary;
import java.nio.charset.StandardCharsets;

/** O Gerenciador de Credenciais do Windows. Em outro sistema não há cofre, e a chave vale só até fechar o jogo. */
public final class KeyVault {
    @SuppressWarnings("checkstyle:MethodName")
    private interface Advapi extends StdCallLibrary {
        boolean CredWriteW(Credential credential, int flags);

        boolean CredReadW(WString target, int type, int flags, PointerByReference out);

        boolean CredDeleteW(WString target, int type, int flags);

        void CredFree(Pointer buffer);
    }

    /** A CREDENTIALW do Windows. */
    @Structure.FieldOrder({"flags", "type", "target", "comment", "writtenLow", "writtenHigh", "size", "blob", "persist", "attributeCount", "attributes", "alias", "user"})
    public static final class Credential extends Structure {
        public int flags;
        public int type = GENERIC;
        public WString target;
        public WString comment;
        public int writtenLow;
        public int writtenHigh;
        public int size;
        public Pointer blob;
        public int persist = THIS_PC;
        public int attributeCount;
        public Pointer attributes;
        public WString alias;
        public WString user;

        public Credential() { }

        Credential(Pointer from) {
            super(from);
            read();
        }
    }

    private static final int GENERIC = 1;
    /** Deste usuário, só neste computador. */
    private static final int THIS_PC = 2;
    private static final Advapi api = load();

    private KeyVault() { }

    private static Advapi load() {
        try {
            return Platform.isWindows() ? Native.load("Advapi32", Advapi.class) : null;
        } catch (LinkageError | RuntimeException e) {
            return null;
        }
    }

    public static boolean exists() { return api != null; }

    private static WString named(String name) { return new WString("PaivaSky/" + name); }

    public static boolean save(String name, String key) {
        if (api == null) return false;
        byte[] bytes = key.getBytes(StandardCharsets.UTF_8);
        try (Memory blob = new Memory(bytes.length)) {
            blob.write(0, bytes, 0, bytes.length);
            Credential c = new Credential();
            c.target = named(name);
            c.user = new WString("PaivaSky");
            c.size = bytes.length;
            c.blob = blob;
            boolean done = api.CredWriteW(c, 0);
            blob.clear();
            return done;
        } finally {
            java.util.Arrays.fill(bytes, (byte) 0);
        }
    }

    /** Nulo se não há nada guardado. */
    public static String read(String name) {
        if (api == null) return null;
        PointerByReference out = new PointerByReference();
        if (!api.CredReadW(named(name), GENERIC, 0, out)) return null;
        try {
            Credential c = new Credential(out.getValue());
            return c.blob == null || c.size <= 0 || c.size > 2560 ? null : new String(c.blob.getByteArray(0, c.size), StandardCharsets.UTF_8);
        } finally {
            api.CredFree(out.getValue());
        }
    }

    public static boolean delete(String name) { return api != null && api.CredDeleteW(named(name), GENERIC, 0); }
}
