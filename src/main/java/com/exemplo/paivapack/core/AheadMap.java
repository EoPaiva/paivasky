package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Door;
import com.exemplo.paivapack.core.DungeonGrid.Mark;
import com.exemplo.paivapack.core.DungeonGrid.Room;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** A dungeon inteira, pelos blocos que o jogo já recebeu: aparece antes de as portas abrirem. */
public final class AheadMap {
    /** O que há entre dois quadrados vizinhos. */
    public enum Between { EMPTY, JOINED, OPEN, WITHER, BLOOD, ENTRANCE }

    private record Gap(Cell from, boolean down) { }

    public static final int COUNT = 6;
    private static final int POINTS = 128;
    private static final int GAP = 4;
    private static final byte NORMAL = 63;
    private static final byte PUZZLE = 66;
    private static final byte TRAP = 62;
    private static final byte MINIBOSS = 74;
    private static final byte FAIRY = 82;
    private static final Set<String> PUZZLES = Set.of("Boxes-Room", "Creeper-Room", "Blaze-Room-1-Low", "Blaze-Room-1-High", "Ice-Silverfish-Room", "Ice-Path", "Trivia-Room", "Teleport-Pad-Room",
            "Three-Chests", "Tic-Tac-Toe-1", "Water Puzzle");
    private static final Set<String> BOSSES = Set.of("King Midas", "Shadow Assassin", "Dragon", "Admin", "Tomioka", "Vinny 8 Ball", "Rare Carpets", "Rare Overgrown");

    /** Vazio no quadrado que tem sala, mas de nome desconhecido; nulo guardado no que não tem nada. */
    private final Map<Cell, String> rooms = new HashMap<>();
    private final Map<Gap, Between> gaps = new HashMap<>();

    public void clear() {
        rooms.clear();
        gaps.clear();
    }

    public void room(Cell at, String name) { rooms.put(at, name); }

    public void empty(Cell at) { rooms.put(at, null); }

    public void between(Cell from, boolean down, Between what) { gaps.put(new Gap(from, down), what); }

    public boolean known(Cell at) { return rooms.containsKey(at); }

    public boolean known(Cell from, boolean down) { return gaps.containsKey(new Gap(from, down)); }

    /** Sobre uma porta o teto fica sempre em uma destas alturas. */
    public static boolean door(int roof) { return roof == 73 || roof == 74 || roof == 81 || roof == 82; }

    /** O nome da sala deste quadrado, mesmo que só outro quadrado dela seja conhecido; vazio se nenhum é. */
    public String name(Cell at) {
        if (rooms.get(at) == null) return "";
        for (Cell c : whole(at)) if (!rooms.get(c).isEmpty()) return rooms.get(c);
        return "";
    }

    private List<Cell> whole(Cell start) {
        List<Cell> all = new ArrayList<>();
        Set<Cell> seen = new HashSet<>(Set.of(start));
        Deque<Cell> open = new ArrayDeque<>(seen);
        while (!open.isEmpty()) {
            Cell c = open.poll();
            all.add(c);
            join(new Gap(c, false), new Cell(c.col() + 1, c.row()), seen, open);
            join(new Gap(c, true), new Cell(c.col(), c.row() + 1), seen, open);
            Cell left = new Cell(c.col() - 1, c.row());
            Cell up = new Cell(c.col(), c.row() - 1);
            join(new Gap(left, false), left, seen, open);
            join(new Gap(up, true), up, seen, open);
        }
        return all;
    }

    private void join(Gap gap, Cell to, Set<Cell> seen, Deque<Cell> open) {
        if (gaps.get(gap) == Between.JOINED && rooms.get(to) != null && seen.add(to)) open.add(to);
    }

    /** A cor que o mapa do jogo daria a esta sala. */
    public static byte color(String name) {
        if (name.isEmpty()) return DungeonGrid.UNKNOWN;
        if (name.startsWith("Entrance")) return DungeonGrid.ENTRANCE;
        if (name.startsWith("Blood")) return DungeonGrid.BLOOD;
        if (name.startsWith("Fairy")) return FAIRY;
        if (name.startsWith("Trap-")) return TRAP;
        return PUZZLES.contains(name) ? PUZZLE : BOSSES.contains(name) ? MINIBOSS : NORMAL;
    }

    /** O mapa do jogo completado com o que já se sabe. @param map nulo se ele ainda não existe */
    public DungeonGrid with(DungeonGrid map) {
        List<Room> all = new ArrayList<>();
        Set<Cell> done = new HashSet<>();
        for (int row = 0; row < COUNT; row++) for (int col = 0; col < COUNT; col++) {
            Cell c = new Cell(col, row);
            if (rooms.get(c) == null || done.contains(c)) continue;
            List<Cell> cells = whole(c);
            done.addAll(cells);
            Room real = map == null ? null : map.rooms().stream().filter(r -> r.color() != DungeonGrid.UNKNOWN && r.cells().stream().anyMatch(cells::contains)).findFirst().orElse(null);
            all.add(real == null ? new Room(color(name(c)), cells, Mark.CLOSED) : new Room(real.color(), cells, real.mark()));
        }
        if (all.isEmpty()) return map;
        Map<Gap, Door> doors = new HashMap<>();
        gaps.forEach((gap, what) -> {
            byte color = switch (what) {
                case WITHER -> DungeonGrid.WITHER;
                case BLOOD -> DungeonGrid.BLOOD;
                case ENTRANCE -> DungeonGrid.ENTRANCE;
                default -> DungeonGrid.UNKNOWN;
            };
            if (what != Between.EMPTY && what != Between.JOINED) doors.put(gap, new Door(gap.from, gap.down, color));
        });
        if (map != null) {
            for (Room r : map.rooms()) if (r.cells().stream().noneMatch(done::contains)) all.add(r);
            for (Door d : map.doors()) if (d.color() != DungeonGrid.UNKNOWN || !doors.containsKey(new Gap(d.from(), d.down()))) doors.put(new Gap(d.from(), d.down()), d);
            return new DungeonGrid(map.left(), map.top(), map.room(), all, List.copyOf(doors.values()));
        }
        int cols = 1 + done.stream().mapToInt(Cell::col).max().orElse(0);
        int rows = 1 + done.stream().mapToInt(Cell::row).max().orElse(0);
        int room = Math.max(cols, rows) > 5 ? 16 : 18;
        int step = room + GAP;
        return new DungeonGrid((POINTS - cols * step + GAP) / 2, (POINTS - rows * step + GAP) / 2, room, all, List.copyOf(doors.values()));
    }
}
