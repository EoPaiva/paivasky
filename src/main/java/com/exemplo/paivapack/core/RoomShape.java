package com.exemplo.paivapack.core;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** Onde há bloco em uma sala que o jogador já visitou, para desenhar o chão dela depois. As posições são as de dentro da sala. */
public final class RoomShape {
    /** Uma beirada do chão, de um canto ao outro. */
    public record Edge(int x0, int z0, int x1, int z1, int y) { }

    public static final int LOW = 30;
    public static final int HIGH = LOW + 127;
    private static final int SIDE = 128;
    /** Uma sala inteira tem uns 4 mil lugares de pisar; acima disto a busca saiu dela. */
    private static final int MOST = 12_000;
    /** Até quanto dá para descer sem ser uma queda. */
    private static final int DROP = 3;
    /** Dois números por coluna: um bit por altura. */
    private final long[] blocks = new long[SIDE * SIDE * 2];
    /** De quantos quadrados do mapa esta sala foi lida. */
    public final int cells;

    public RoomShape(int cells) { this.cells = cells; }

    private static boolean inside(int x, int y, int z) { return x >= 0 && z >= 0 && x < SIDE && z < SIDE && y >= LOW && y <= HIGH; }

    public void set(int x, int y, int z) {
        if (inside(x, y, z)) blocks[(x + z * SIDE) * 2 + (y - LOW >> 6)] |= 1L << (y - LOW & 63);
    }

    public boolean solid(int x, int y, int z) { return inside(x, y, z) && (blocks[(x + z * SIDE) * 2 + (y - LOW >> 6)] >>> (y - LOW & 63) & 1) != 0; }

    private boolean stand(int x, int y, int z) { return solid(x, y - 1, z) && !solid(x, y, z) && !solid(x, y + 1, z); }

    public void save(Path path) throws IOException {
        Files.createDirectories(path.getParent());
        Path fresh = path.resolveSibling(path.getFileName() + ".novo");
        try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(Files.newOutputStream(fresh), 1 << 16))) {
            out.writeInt(cells);
            for (long l : blocks) out.writeLong(l);
        }
        Files.move(fresh, path, StandardCopyOption.REPLACE_EXISTING);
    }

    public static RoomShape load(Path path) throws IOException {
        try (DataInputStream in = new DataInputStream(new GZIPInputStream(Files.newInputStream(path), 1 << 16))) {
            RoomShape shape = new RoomShape(in.readInt());
            for (int i = 0; i < shape.blocks.length; i++) shape.blocks[i] = in.readLong();
            return shape;
        }
    }

    /** Só de quantos quadrados é o desenho guardado: não lê o resto. Zero se não há arquivo bom. */
    public static int cells(Path path) {
        if (!Files.exists(path)) return 0;
        try (DataInputStream in = new DataInputStream(new GZIPInputStream(Files.newInputStream(path)))) {
            return in.readInt();
        } catch (IOException e) {
            return 0; // a sala é lida de novo
        }
    }

    /** As beiradas do chão em que dá para andar a partir destes lugares. */
    public List<Edge> floor(List<int[]> from) {
        Set<Integer> floor = new HashSet<>();
        Deque<Integer> open = new ArrayDeque<>();
        for (int[] p : from) reach(p[0], p[1], p[2], floor, open);
        while (!open.isEmpty() && floor.size() < MOST) {
            int at = open.pop();
            int x = at & 127;
            int z = at >> 7 & 127;
            int y = (at >> 14) + LOW;
            reach(x + 1, y, z, floor, open);
            reach(x - 1, y, z, floor, open);
            reach(x, y, z + 1, floor, open);
            reach(x, y, z - 1, floor, open);
        }
        // Os pedaços de uma mesma linha ficam em ordem, e os que se encostam viram um só
        TreeSet<Long> along = new TreeSet<>();
        TreeSet<Long> across = new TreeSet<>();
        for (int at : floor) {
            int x = at & 127;
            int z = at >> 7 & 127;
            int y = at >> 14;
            if (z == 0 || !floor.contains(at - 128)) along.add(line(y, z, x));
            if (z == 127 || !floor.contains(at + 128)) along.add(line(y, z + 1, x));
            if (x == 0 || !floor.contains(at - 1)) across.add(line(y, x, z));
            if (x == 127 || !floor.contains(at + 1)) across.add(line(y, x + 1, z));
        }
        List<Edge> edges = new ArrayList<>();
        join(along, true, edges);
        join(across, false, edges);
        return edges;
    }

    private void reach(int x, int y, int z, Set<Integer> floor, Deque<Integer> open) {
        for (int up : new int[] {0, 1, -1, -2, -DROP}) {
            if (!stand(x, y + up, z)) continue;
            int key = x | z << 7 | y + up - LOW << 14;
            if (floor.add(key)) open.push(key);
            return;
        }
    }

    private static long line(int y, int line, int at) { return (long) y << 32 | (long) line << 16 | at; }

    private static void join(TreeSet<Long> parts, boolean along, List<Edge> edges) {
        long first = -1;
        long last = -2;
        for (long part : parts) {
            if (part != last + 1) {
                if (first >= 0) edges.add(edge(first, last, along));
                first = part;
            }
            last = part;
        }
        if (first >= 0) edges.add(edge(first, last, along));
    }

    private static Edge edge(long first, long last, boolean along) {
        int y = (int) (first >> 32) + LOW;
        int line = (int) (first >> 16 & 0xFFFF);
        int from = (int) (first & 0xFFFF);
        int to = (int) (last & 0xFFFF) + 1;
        return along ? new Edge(from, line, to, line, y) : new Edge(line, from, line, to, y);
    }
}
