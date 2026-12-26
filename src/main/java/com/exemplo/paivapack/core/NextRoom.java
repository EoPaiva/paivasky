package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Door;
import com.exemplo.paivapack.core.DungeonGrid.Mark;
import com.exemplo.paivapack.core.DungeonGrid.Room;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Para onde ir depois de limpar uma sala, só com o que o mapa já mostra: a sala aberta mais perto em que ninguém está.
 *
 * @param way   os quadrados do caminho, do jogador até a sala
 * @param doors quantas portas há no caminho
 */
public record NextRoom(Room room, List<Cell> way, int doors) {
    private static final byte FAIRY = 82;
    /** Quem está mais perto chega antes: a sala só vale a pena se as outras são bem mais longe. */
    private static final int THEIRS = 4;

    /**
     * @param team    onde está cada um dos outros
     * @param missing se faltam secrets em uma sala já limpa
     * @return nulo se o jogador ainda está em uma sala por limpar, ou se não há para onde ir
     */
    public static NextRoom of(DungeonGrid grid, Cell me, List<Cell> team, Predicate<Room> missing) {
        Room here = at(grid, me);
        if (here == null || open(here)) return null;
        Map<Cell, Cell> from = new HashMap<>();
        Map<Cell, Integer> mine = walk(grid, me, from);
        List<Map<Cell, Integer>> theirs = team.stream().filter(c -> at(grid, c) != null).map(c -> walk(grid, c, new HashMap<>())).toList();
        NextRoom next = best(grid, here, team, mine, theirs, from, NextRoom::open);
        return next != null ? next : best(grid, here, team, mine, theirs, from, r -> r.mark() == Mark.DONE && missing.test(r));
    }

    /** A sala por limpar mais perto deste lugar em que ninguém está, seja quem for que esteja aqui. Nulo se não há. */
    public static NextRoom near(DungeonGrid grid, Cell place, List<Cell> team) {
        Room here = at(grid, place);
        if (here == null) return null;
        Map<Cell, Cell> from = new HashMap<>();
        return best(grid, here, team, walk(grid, place, from), List.of(), from, NextRoom::open);
    }

    /** O caminho até a sala que está neste quadrado, mesmo que haja outra mais perto. Nulo se não dá para chegar. */
    public static NextRoom to(DungeonGrid grid, Cell me, Cell place) {
        Room here = at(grid, me);
        if (here == null) return null;
        Map<Cell, Cell> from = new HashMap<>();
        return best(grid, here, List.of(), walk(grid, me, from), List.of(), from, r -> r.cells().contains(place));
    }

    /**
     * Para quem pular: o companheiro que está mais perto de uma sala livre do que o jogador.
     *
     * @return o lugar dele na lista, ou -1 se andar é tão bom quanto pular
     */
    public static int leap(DungeonGrid grid, Cell me, List<Cell> team) {
        List<Cell> all = team.stream().filter(Objects::nonNull).toList();
        NextRoom mine = near(grid, me, all);
        int least = mine == null ? Integer.MAX_VALUE : mine.doors - 1; // pular também custa uns segundos
        int best = -1;
        for (int i = 0; i < team.size(); i++) {
            NextRoom his = team.get(i) == null ? null : near(grid, team.get(i), all);
            if (his == null || his.doors >= least) continue;
            least = his.doors;
            best = i;
        }
        return best;
    }

    /** O caminho até a porta que dá nesta sala; nulo se o mapa não mostra essa porta. */
    DoorWay door(DungeonGrid grid) {
        if (way.size() < 2) return null;
        Cell from = way.get(way.size() - 2);
        Cell to = way.getLast();
        for (Door d : grid.doors()) {
            if (d.from().equals(from) && d.to().equals(to) || d.from().equals(to) && d.to().equals(from)) return new DoorWay(d, way.subList(0, way.size() - 1), 0);
        }
        return null;
    }

    /** Quantas portas há do jogador até esta sala, ou -1 se não dá para chegar. */
    public static int doors(DungeonGrid grid, Cell me, Room to) {
        Map<Cell, Cell> from = new HashMap<>();
        Map<Cell, Integer> far = walk(grid, me, from);
        Cell end = to.cells().stream().filter(far::containsKey).min(Comparator.comparingInt(far::get)).orElse(null);
        if (end == null) return -1;
        int doors = 0;
        for (Cell c = end; from.get(c) != null; c = from.get(c)) if (at(grid, c) != at(grid, from.get(c))) doors++;
        return doors;
    }

    private static NextRoom best(DungeonGrid grid, Room here, List<Cell> team, Map<Cell, Integer> mine, List<Map<Cell, Integer>> theirs, Map<Cell, Cell> from, Predicate<Room> wanted) {
        Cell to = null;
        Room room = null;
        int least = Integer.MAX_VALUE;
        for (Room r : grid.rooms()) {
            if (r == here || !wanted.test(r) || team.stream().anyMatch(r.cells()::contains)) continue;
            for (Cell c : r.cells()) {
                Integer far = mine.get(c);
                if (far == null) continue;
                int cost = far + (theirs.stream().anyMatch(t -> t.getOrDefault(c, Integer.MAX_VALUE) < far) ? THEIRS : 0);
                if (cost >= least) continue;
                least = cost;
                to = c;
                room = r;
            }
        }
        if (to == null) return null;
        List<Cell> way = new ArrayList<>();
        int doors = 0;
        for (Cell c = to; c != null; c = from.get(c)) {
            if (!way.isEmpty() && at(grid, c) != at(grid, way.getFirst())) doors++;
            way.addFirst(c);
        }
        return new NextRoom(room, way, doors);
    }

    /** Ainda tem o que limpar. */
    static boolean open(Room r) { return (r.mark() == Mark.NONE || r.mark() == Mark.CLOSED) && r.color() != DungeonGrid.ENTRANCE && r.color() != DungeonGrid.BLOOD && r.color() != FAIRY; }

    static Room at(DungeonGrid grid, Cell cell) {
        for (Room r : grid.rooms()) if (r.cells().contains(cell)) return r;
        return null;
    }

    /** A distância até cada quadrado, sem passar por porta trancada nem por sala que ninguém abriu. */
    static Map<Cell, Integer> walk(DungeonGrid grid, Cell start, Map<Cell, Cell> from) {
        Map<Cell, Integer> far = new HashMap<>(Map.of(start, 0));
        Deque<Cell> next = new ArrayDeque<>(List.of(start));
        while (!next.isEmpty()) {
            Cell c = next.poll();
            Room room = at(grid, c);
            if (room == null || room.mark() == Mark.CLOSED && !c.equals(start)) continue;
            for (Cell to : List.of(new Cell(c.col() + 1, c.row()), new Cell(c.col() - 1, c.row()), new Cell(c.col(), c.row() + 1), new Cell(c.col(), c.row() - 1))) {
                if (far.containsKey(to) || !room.cells().contains(to) && !door(grid, c, to)) continue;
                far.put(to, far.get(c) + 1);
                from.put(to, c);
                next.add(to);
            }
        }
        return far;
    }

    private static boolean door(DungeonGrid grid, Cell a, Cell b) {
        for (Door d : grid.doors()) {
            Cell to = d.to();
            if ((d.from().equals(a) && to.equals(b) || d.from().equals(b) && to.equals(a)) && d.color() != DungeonGrid.WITHER && d.color() != DungeonGrid.BLOOD) return true;
        }
        return false;
    }
}
