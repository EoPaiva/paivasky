package com.exemplo.paivasky.servidor;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/** Lê o formato em que o Minecraft guarda itens. Grupos viram Map, listas viram List, o resto vira número ou texto. */
final class Nbt {
    private static final int DEEPEST = 64;
    private static final int LARGEST = 16 << 20;

    private Nbt() { }

    /** @param packed base64 de um arquivo compactado; vazio quando não dá para ler */
    static Map<String, Object> read(String packed) {
        if (packed.isEmpty()) return Map.of();
        try (var in = new DataInputStream(new Bounded(new GZIPInputStream(new ByteArrayInputStream(Base64.getMimeDecoder().decode(packed)))))) {
            if (in.readByte() != 10) return Map.of();
            in.readUTF();
            return map(value(in, 10, 0));
        } catch (IOException | IllegalArgumentException e) {
            return Map.of();
        }
    }

    @SuppressWarnings("unchecked")
    static Map<String, Object> map(Object o) { return o instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of(); }

    static List<?> list(Object o) { return o instanceof List<?> l ? l : List.of(); }

    static String text(Object o) { return o instanceof String s ? s : ""; }

    static int whole(Object o) { return o instanceof Number n ? n.intValue() : 0; }

    private static Object value(DataInputStream in, int type, int depth) throws IOException {
        if (depth > DEEPEST) throw new IOException("fundo demais");
        return switch (type) {
            case 1 -> (int) in.readByte();
            case 2 -> (int) in.readShort();
            case 3 -> in.readInt();
            case 4 -> in.readLong();
            case 5 -> in.readFloat();
            case 6 -> in.readDouble();
            case 7 -> skip(in, 1);
            case 8 -> in.readUTF();
            case 9 -> {
                int kind = in.readByte();
                int size = in.readInt();
                if (kind == 0 && size > 0) throw new IOException("lista torta");
                List<Object> all = new ArrayList<>();
                for (int i = 0; i < size; i++) all.add(value(in, kind, depth + 1));
                yield all;
            }
            case 10 -> {
                Map<String, Object> all = new LinkedHashMap<>();
                for (int kind; (kind = in.readByte()) != 0; ) {
                    String name = in.readUTF();
                    all.put(name, value(in, kind, depth + 1));
                }
                yield all;
            }
            case 11 -> skip(in, 4);
            case 12 -> skip(in, 8);
            default -> throw new IOException("tipo " + type);
        };
    }

    /** Listas de números não interessam a nenhuma tela. */
    private static String skip(DataInputStream in, int each) throws IOException {
        in.skipNBytes((long) Math.max(0, in.readInt()) * each);
        return "";
    }

    /** Para de ler um arquivo que cresce sem fim ao ser aberto. */
    private static final class Bounded extends java.io.FilterInputStream {
        private int left = LARGEST;

        Bounded(java.io.InputStream in) { super(in); }

        @Override
        public int read() throws IOException {
            spend(1);
            return super.read();
        }

        @Override
        public int read(byte[] to, int from, int size) throws IOException {
            int n = super.read(to, from, size);
            if (n > 0) spend(n);
            return n;
        }

        @Override
        public long skip(long n) throws IOException {
            long done = super.skip(n);
            spend((int) Math.min(done, Integer.MAX_VALUE));
            return done;
        }

        private void spend(int n) throws IOException {
            left -= n;
            if (left < 0) throw new IOException("grande demais");
        }
    }
}
