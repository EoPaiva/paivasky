package com.exemplo.paivapack.core;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Um MP4 com uma faixa de vídeo H.264, sem áudio. Escreve, lê o que escreveu e recorta sem comprimir de novo. */
public final class Mp4 {
    /** @param start milissegundos desde o começo do vídeo */
    public record Sample(byte[] data, long start, boolean key) { }

    /** @param sps e @param pps o cabeçalho que o player precisa para abrir a imagem */
    public record Clip(int width, int height, byte[] sps, byte[] pps, List<Sample> samples, long length) {
        /** Só de "from" a "to", a partir do ponto de entrada mais perto. Nulo se não sobra nada. */
        public Clip trim(long from, long to) {
            int first = -1;
            for (int i = 0; i < samples.size(); i++) if (samples.get(i).key && (first < 0 || samples.get(i).start <= from)) first = i;
            if (first < 0) return null;
            long zero = samples.get(first).start;
            List<Sample> kept = new ArrayList<>();
            for (int i = first; i < samples.size() && samples.get(i).start < to; i++) kept.add(new Sample(samples.get(i).data, samples.get(i).start - zero, samples.get(i).key));
            return kept.isEmpty() ? null : new Clip(width, height, sps, pps, kept, Math.min(to, length) - zero);
        }
    }

    private static final int[] UNIT = {0x10000, 0, 0, 0, 0x10000, 0, 0, 0, 0x40000000};

    private Mp4() { }

    // ---- H.264

    /** As partes de um quadro como o codificador entrega, separadas por 00 00 01. */
    public static List<byte[]> parts(byte[] stream) {
        List<byte[]> out = new ArrayList<>();
        int from = -1;
        for (int i = 0; i + 2 < stream.length; i++) {
            if (stream[i] != 0 || stream[i + 1] != 0 || stream[i + 2] != 1) continue;
            if (from >= 0) out.add(slice(stream, from, i));
            from = i + 3;
            i += 2;
        }
        if (from >= 0) out.add(slice(stream, from, stream.length));
        return out;
    }

    private static byte[] slice(byte[] of, int from, int to) {
        while (to > from && of[to - 1] == 0) to--; // os zeros são do próximo separador
        return java.util.Arrays.copyOfRange(of, from, to);
    }

    public static int type(byte[] part) { return part.length == 0 ? 0 : part[0] & 31; }

    /** O quadro no formato do MP4: cada parte com o tamanho na frente, sem os cabeçalhos repetidos. */
    public static byte[] pack(byte[] stream) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(stream.length + 16);
        for (byte[] p : parts(stream)) {
            int type = type(p);
            if (type == 7 || type == 8 || type == 9 || p.length == 0) continue;
            out.writeBytes(ByteBuffer.allocate(4).putInt(p.length).array());
            out.writeBytes(p);
        }
        return out.toByteArray();
    }

    // ---- escrever

    private interface Body { void write(ByteArrayOutputStream to); }

    private static void box(ByteArrayOutputStream to, String name, Body body) {
        ByteArrayOutputStream in = new ByteArrayOutputStream();
        body.write(in);
        ints(to, in.size() + 8);
        to.writeBytes(name.getBytes(StandardCharsets.US_ASCII));
        to.writeBytes(in.toByteArray());
    }

    private static void ints(ByteArrayOutputStream to, int... values) { for (int v : values) to.writeBytes(ByteBuffer.allocate(4).putInt(v).array()); }

    private static void shorts(ByteArrayOutputStream to, int... values) { for (int v : values) to.writeBytes(ByteBuffer.allocate(2).putShort((short) v).array()); }

    public static byte[] write(Clip c) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        box(out, "ftyp", b -> {
            b.writeBytes("isom".getBytes(StandardCharsets.US_ASCII));
            ints(b, 0x200);
            b.writeBytes("isomiso2avc1mp41".getBytes(StandardCharsets.US_ASCII));
        });
        int size = head(c, 0).length; // o tamanho não depende de onde os dados começam
        out.writeBytes(head(c, out.size() + size + 8));
        long data = c.samples.stream().mapToLong(s -> s.data.length).sum();
        ints(out, Math.toIntExact(data + 8));
        out.writeBytes("mdat".getBytes(StandardCharsets.US_ASCII));
        for (Sample s : c.samples) out.writeBytes(s.data);
        return out.toByteArray();
    }

    private static byte[] head(Clip c, int data) {
        int length = Math.toIntExact(c.length);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        box(out, "moov", moov -> {
            box(moov, "mvhd", b -> {
                ints(b, 0, 0, 0, 1000, length, 0x10000);
                shorts(b, 0x100, 0);
                ints(b, 0, 0);
                ints(b, UNIT);
                ints(b, 0, 0, 0, 0, 0, 0, 2);
            });
            box(moov, "trak", trak -> {
                box(trak, "tkhd", b -> {
                    ints(b, 3, 0, 0, 1, 0, length, 0, 0);
                    shorts(b, 0, 0, 0, 0);
                    ints(b, UNIT);
                    ints(b, c.width << 16, c.height << 16);
                });
                box(trak, "mdia", mdia -> {
                    box(mdia, "mdhd", b -> {
                        ints(b, 0, 0, 0, 1000, length);
                        shorts(b, 0x55C4, 0);
                    });
                    box(mdia, "hdlr", b -> {
                        ints(b, 0, 0);
                        b.writeBytes("vide".getBytes(StandardCharsets.US_ASCII));
                        ints(b, 0, 0, 0);
                        b.write(0);
                    });
                    box(mdia, "minf", minf -> {
                        box(minf, "vmhd", b -> {
                            ints(b, 1);
                            shorts(b, 0, 0, 0, 0);
                        });
                        box(minf, "dinf", dinf -> box(dinf, "dref", b -> {
                            ints(b, 0, 1);
                            box(b, "url ", u -> ints(u, 1));
                        }));
                        box(minf, "stbl", stbl -> table(stbl, c, data));
                    });
                });
            });
        });
        return out.toByteArray();
    }

    private static void table(ByteArrayOutputStream stbl, Clip c, int data) {
        box(stbl, "stsd", b -> {
            ints(b, 0, 1);
            box(b, "avc1", a -> {
                shorts(a, 0, 0, 0, 1, 0, 0);
                ints(a, 0, 0, 0);
                shorts(a, c.width, c.height);
                ints(a, 0x480000, 0x480000, 0);
                shorts(a, 1);
                a.writeBytes(new byte[32]);
                shorts(a, 24, -1);
                box(a, "avcC", v -> {
                    v.write(1);
                    v.write(c.sps, 1, 3);
                    v.write(0xFF);
                    v.write(0xE1);
                    shorts(v, c.sps.length);
                    v.writeBytes(c.sps);
                    v.write(1);
                    shorts(v, c.pps.length);
                    v.writeBytes(c.pps);
                });
            });
        });
        List<Sample> all = c.samples;
        box(stbl, "stts", b -> {
            ints(b, 0, all.size());
            // Cada quadro dura até o próximo: a velocidade de verdade fica guardada mesmo quando o jogo engasga
            for (int i = 0; i < all.size(); i++) ints(b, 1, (int) Math.max(1, (i + 1 < all.size() ? all.get(i + 1).start : c.length) - all.get(i).start));
        });
        box(stbl, "stss", b -> {
            ints(b, 0, (int) all.stream().filter(Sample::key).count());
            for (int i = 0; i < all.size(); i++) if (all.get(i).key) ints(b, i + 1);
        });
        box(stbl, "stsc", b -> ints(b, 0, 1, 1, all.size(), 1));
        box(stbl, "stsz", b -> {
            ints(b, 0, 0, all.size());
            for (Sample s : all) ints(b, s.data.length);
        });
        box(stbl, "stco", b -> ints(b, 0, 1, data));
    }

    // ---- ler

    private static ByteBuffer find(ByteBuffer in, String... path) throws IOException {
        ByteBuffer at = in;
        for (String name : path) {
            ByteBuffer found = null;
            while (at.remaining() >= 8) {
                int size = at.getInt(at.position());
                if (size < 8 || size > at.remaining()) throw new IOException("MP4 quebrado");
                byte[] tag = new byte[4];
                at.get(at.position() + 4, tag);
                ByteBuffer body = at.slice(at.position() + 8, size - 8);
                at.position(at.position() + size);
                if (!new String(tag, StandardCharsets.US_ASCII).equals(name)) continue;
                found = body;
                break;
            }
            if (found == null) throw new IOException("MP4 sem " + name);
            at = found;
        }
        return at;
    }

    /** Lê um vídeo que o próprio mod gravou. */
    public static Clip read(Path file) throws IOException {
        byte[] raw = Files.readAllBytes(file);
        try {
            ByteBuffer trak = find(ByteBuffer.wrap(raw), "moov", "trak");
            ByteBuffer head = find(trak.duplicate(), "mdia", "mdhd");
            if (head.getInt(12) != 1000) throw new IOException("MP4 de outro programa");
            long length = head.getInt(16);
            ByteBuffer stbl = find(trak.duplicate(), "mdia", "minf", "stbl");
            ByteBuffer stsd = find(stbl.duplicate(), "stsd");
            stsd.position(8);
            ByteBuffer avc = find(stsd.slice(), "avc1");
            int width = avc.getShort(24);
            int height = avc.getShort(26);
            avc.position(78);
            ByteBuffer config = find(avc.slice(), "avcC");
            byte[] sps = new byte[config.getShort(6)];
            config.get(8, sps);
            byte[] pps = new byte[config.getShort(9 + sps.length)];
            config.get(11 + sps.length, pps);
            ByteBuffer times = find(stbl.duplicate(), "stts");
            ByteBuffer keys = find(stbl.duplicate(), "stss");
            ByteBuffer sizes = find(stbl.duplicate(), "stsz");
            int at = find(stbl.duplicate(), "stco").getInt(8);
            java.util.Set<Integer> starts = new java.util.HashSet<>();
            for (int i = 0; i < keys.getInt(4); i++) starts.add(keys.getInt(8 + 4 * i));
            List<Sample> samples = new ArrayList<>();
            long clock = 0;
            for (int i = 0; i < sizes.getInt(8); i++) {
                int size = sizes.getInt(12 + 4 * i);
                samples.add(new Sample(java.util.Arrays.copyOfRange(raw, at, at + size), clock, starts.contains(i + 1)));
                at += size;
                clock += times.getInt(12 + 8 * i);
            }
            if (at > raw.length) throw new IOException("MP4 cortado");
            return new Clip(width, height, sps, pps, samples, length);
        } catch (IndexOutOfBoundsException | IllegalArgumentException | NegativeArraySizeException e) {
            throw new IOException("MP4 quebrado", e);
        }
    }
}
