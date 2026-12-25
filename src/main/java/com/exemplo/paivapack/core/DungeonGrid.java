package com.exemplo.paivapack.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * As salas e portas que o mapa da dungeon já mostra, lidas das cores dele.
 *
 * @param left ponto do mapa em que começa a primeira coluna
 * @param room lado de uma sala, em pontos do mapa
 */
public record DungeonGrid(int left, int top, int room, List<Room> rooms, List<Door> doors) {
    /** O sinal no meio da sala. CLOSED: ninguém abriu ainda. */
    public enum Mark { NONE, DONE, PERFECT, FAILED, CLOSED }

    public record Cell(int col, int row) { }

    public record Room(byte color, List<Cell> cells, Mark mark) {
        /** Onde escrever: o meio, ou o canto das salas em L. */
        public float[] center() {
            int minCol = 9, minRow = 9, maxCol = 0, maxRow = 0;
            for (Cell c : cells) {
                minCol = Math.min(minCol, c.col);
                minRow = Math.min(minRow, c.row);
                maxCol = Math.max(maxCol, c.col);
                maxRow = Math.max(maxRow, c.row);
            }
            if (cells.size() == 3 && maxCol > minCol && maxRow > minRow) {
                for (Cell c : cells) {
                    long near = cells.stream().filter(o -> Math.abs(o.col - c.col) + Math.abs(o.row - c.row) == 1).count();
                    if (near == 2) return new float[] {c.col, c.row};
                }
            }
            return new float[] {(minCol + maxCol) / 2F, (minRow + maxRow) / 2F};
        }
    }

    /** @param down a porta fica embaixo do quadrado; senão, à direita */
    public record Door(Cell from, boolean down, byte color) {
        /** Precisa de chave. */
        public boolean locked() { return color == WITHER || color == BLOOD; }

        /** O quadrado do outro lado. */
        public Cell to() { return down ? new Cell(from.col, from.row + 1) : new Cell(from.col + 1, from.row); }

        /** O menor x e o menor z dos três blocos por três que ela ocupa no mundo. */
        public int[] corner() {
            int side = 14;
            int edge = 30;
            return new int[] {WORLD_START + from.col * RoomPrint.SIZE + (down ? side : edge), WORLD_START + from.row * RoomPrint.SIZE + (down ? edge : side)};
        }
    }

    public static final byte ENTRANCE = 30;
    public static final byte BLOOD = 18;
    public static final byte UNKNOWN = 85;
    public static final byte WITHER = 119;
    private static final byte WHITE = 34;
    private static final int GAP = 4;
    private static final int SMALLEST = 14;
    private static final int LARGEST = 20;
    private static final int COUNT = 6;
    /** A dungeon começa sempre neste bloco, e cada sala tem 32. */
    private static final int WORLD_START = -200;

    /** O quadrado do lado de lá da porta, visto da entrada; nulo se o mapa ainda não diz qual é. */
    public Cell beyond(Door door) {
        Set<Cell> near = new HashSet<>();
        for (Room r : rooms) if (r.color == ENTRANCE) near.addAll(r.cells);
        return beyond(door, near);
    }

    /** O mesmo, visto de onde o jogador está, para quando o mapa ainda não liga a entrada até a porta. */
    public Cell beyond(Door door, Cell me) {
        Cell there = beyond(door);
        if (there == null) there = beyond(door, new HashSet<>(Set.of(me)));
        if (there != null) return there;
        // Há outro caminho até lá: o lado de cá é a sala do jogador
        return together(me, door.from) ? door.to() : together(me, door.to()) ? door.from : null;
    }

    private boolean together(Cell a, Cell b) { return a.equals(b) || rooms.stream().anyMatch(r -> r.cells.contains(a) && r.cells.contains(b)); }

    private Cell beyond(Door door, Set<Cell> near) {
        for (boolean grew = !near.isEmpty(); grew;) {
            grew = false;
            for (Room r : rooms) if (r.cells.stream().anyMatch(near::contains)) grew |= near.addAll(r.cells);
            for (Door d : doors) if (!d.equals(door) && (near.contains(d.from) || near.contains(d.to()))) grew |= near.add(d.from) | near.add(d.to());
        }
        boolean from = near.contains(door.from);
        return from == near.contains(door.to()) ? null : from ? door.to() : door.from;
    }

    /** O quadrado da grade em que está uma posição do mundo. */
    public static Cell cell(double x, double z) {
        return new Cell((int) Math.floor((x - WORLD_START) / RoomPrint.SIZE), (int) Math.floor((z - WORLD_START) / RoomPrint.SIZE));
    }

    /** De um quadrado para o outro, em pontos do mapa. */
    public int step() { return room + GAP; }

    /** O quadrado em que cai um ponto do mapa. */
    public Cell at(double px, double py) { return new Cell((int) Math.floor((px - left) / step()), (int) Math.floor((py - top) / step())); }

    /** Onde fica no mapa uma posição do mundo. */
    public float x(double world) { return left + (float) (world - WORLD_START) / RoomPrint.SIZE * step(); }

    public float y(double world) { return top + (float) (world - WORLD_START) / RoomPrint.SIZE * step(); }

    /** @return nulo se o mapa ainda não tem a entrada */
    public static DungeonGrid of(byte[] colors, int size) {
        for (int i = 0; i < colors.length; i++) {
            if (colors[i] != ENTRANCE) continue;
            int run = 1;
            while (i % size + run < size && colors[i + run] == ENTRANCE) run++;
            if (run >= SMALLEST && run <= LARGEST) return read(colors, size, start(i % size, run), start(i / size, run), run);
            i += run - 1;
        }
        return null;
    }

    /** Nos andares pequenos a primeira coluna do mapa fica vazia e não conta. */
    private static int start(int at, int room) {
        int first = at % (room + GAP);
        return first == 0 ? room + GAP : first;
    }

    private static DungeonGrid read(byte[] map, int size, int left, int top, int room) {
        int step = room + GAP;
        int cols = Math.min(COUNT, (size - left + GAP) / step);
        int rows = Math.min(COUNT, (size - top + GAP) / step);
        boolean[] seen = new boolean[cols * rows];
        List<Room> rooms = new ArrayList<>();
        List<Door> doors = new ArrayList<>();
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                int at = (top + row * step) * size + left + col * step;
                byte color = map[at];
                if (color == 0) continue;
                // Entre dois quadrados da mesma sala o vão é todo pintado; em uma porta, só o meio
                if (col + 1 < cols && map[at + room + 1] == 0) {
                    byte door = map[at + room + 1 + room / 2 * size];
                    if (door != 0) doors.add(new Door(new Cell(col, row), false, door));
                }
                if (row + 1 < rows && map[at + (room + 1) * size] == 0) {
                    byte door = map[at + (room + 1) * size + room / 2];
                    if (door != 0) doors.add(new Door(new Cell(col, row), true, door));
                }
                if (seen[row * cols + col]) continue;
                List<Cell> cells = new ArrayList<>();
                Deque<Cell> open = new ArrayDeque<>(List.of(new Cell(col, row)));
                seen[row * cols + col] = true;
                Mark mark = Mark.NONE;
                while (!open.isEmpty()) {
                    Cell c = open.poll();
                    cells.add(c);
                    int from = (top + c.row * step) * size + left + c.col * step;
                    if (mark == Mark.NONE) mark = mark(map, size, from, room, color);
                    if (c.col + 1 < cols && map[from + room + 1] == color) join(seen, cols, open, c.col + 1, c.row);
                    if (c.col > 0 && map[from - 2] == color) join(seen, cols, open, c.col - 1, c.row);
                    if (c.row + 1 < rows && map[from + (room + 1) * size] == color) join(seen, cols, open, c.col, c.row + 1);
                    if (c.row > 0 && map[from - 2 * size] == color) join(seen, cols, open, c.col, c.row - 1);
                }
                rooms.add(new Room(color, cells, mark));
            }
        }
        return new DungeonGrid(left, top, room, rooms, doors);
    }

    private static void join(boolean[] seen, int cols, Deque<Cell> open, int col, int row) {
        if (seen[row * cols + col]) return;
        seen[row * cols + col] = true;
        open.add(new Cell(col, row));
    }

    private static Mark mark(byte[] map, int size, int from, int room, byte color) {
        if (color == UNKNOWN) return Mark.CLOSED;
        for (int y = room / 2 - 2; y <= room / 2 + 2; y++) {
            for (int x = room / 2 - 2; x <= room / 2 + 2; x++) {
                byte c = map[from + y * size + x];
                if (c == color) continue;
                if (c == WHITE) return Mark.DONE;
                if (c == ENTRANCE) return Mark.PERFECT;
                if (c == BLOOD) return Mark.FAILED;
            }
        }
        return Mark.NONE;
    }
}
