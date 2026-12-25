package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Door;
import com.exemplo.paivapack.core.DungeonGrid.Mark;
import com.exemplo.paivapack.core.DungeonGrid.Room;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.Predicate;

/**
 * O caminho mais rápido até a sala do sangue pelo que o mapa mostra, contando o tempo de achar cada chave.
 *
 * @param cells os quadrados, do jogador até a sala do sangue
 * @param doors as portas trancadas do caminho, na ordem; cada uma pede uma chave, e a última é a do sangue
 */
public record BloodWay(List<Cell> cells, List<Door> doors) {
    /** Achar uma chave demora mais ou menos o mesmo que correr por oito quadrados. */
    private static final int LOCKED = 8;

    private record Stop(Cell cell, int cost) { }

    /**
     * @param shut se esta porta ainda está trancada
     * @return nulo se o sangue já abriu, se a porta dele não está no mapa ou se não dá para chegar
     */
    public static BloodWay of(DungeonGrid grid, Cell me, Predicate<Door> shut) {
        Door blood = grid.doors().stream().filter(d -> d.color() == DungeonGrid.BLOOD && shut.test(d)).findFirst().orElse(null);
        if (blood == null) return null;
        Map<Cell, Room> rooms = new HashMap<>();
        for (Room r : grid.rooms()) for (Cell c : r.cells()) rooms.put(c, r);
        if (!rooms.containsKey(me)) return null;
        Map<Cell, Integer> cost = new HashMap<>(Map.of(me, 0));
        Map<Cell, Cell> from = new HashMap<>();
        Set<Cell> done = new HashSet<>();
        PriorityQueue<Stop> next = new PriorityQueue<>(Comparator.comparingInt(Stop::cost));
        next.add(new Stop(me, 0));
        while (!next.isEmpty()) {
            Cell c = next.poll().cell;
            if (!done.add(c)) continue;
            Room here = rooms.get(c);
            if (here == null) continue;
            for (Cell to : List.of(new Cell(c.col() + 1, c.row()), new Cell(c.col() - 1, c.row()), new Cell(c.col(), c.row() + 1), new Cell(c.col(), c.row() - 1))) {
                Door door = door(grid, c, to);
                if (door == null && rooms.get(to) != here) continue;
                int all = cost.get(c) + 1 + (door != null && door.locked() && shut.test(door) ? LOCKED : 0);
                if (all >= cost.getOrDefault(to, Integer.MAX_VALUE)) continue;
                cost.put(to, all);
                from.put(to, c);
                next.add(new Stop(to, all));
            }
        }
        Cell end = end(rooms, blood, cost);
        if (end == null) return null;
        List<Cell> way = new ArrayList<>();
        List<Door> locked = new ArrayList<>();
        for (Cell c = end; c != null; c = from.get(c)) {
            Door door = way.isEmpty() ? null : door(grid, c, way.getFirst());
            if (door != null && door.locked() && shut.test(door)) locked.addFirst(door);
            way.addFirst(c);
        }
        return new BloodWay(way, locked);
    }

    /** Quantas chaves ainda faltam, contando a do sangue. */
    public int keys() { return doors.size(); }

    /** O lado de lá da porta do sangue: a sala dele, ou o quadrado em que se chega por último. */
    private static Cell end(Map<Cell, Room> rooms, Door blood, Map<Cell, Integer> cost) {
        for (Cell side : List.of(blood.from(), blood.to())) {
            Room r = rooms.get(side);
            if (r != null && r.color() == DungeonGrid.BLOOD && r.mark() != Mark.CLOSED) return cost.containsKey(side) ? side : null;
        }
        Integer a = cost.get(blood.from());
        Integer b = cost.get(blood.to());
        if (a == null || b == null) return null;
        return a > b ? blood.from() : blood.to();
    }

    private static Door door(DungeonGrid grid, Cell a, Cell b) {
        for (Door d : grid.doors()) if (d.from().equals(a) && d.to().equals(b) || d.from().equals(b) && d.to().equals(a)) return d;
        return null;
    }
}
