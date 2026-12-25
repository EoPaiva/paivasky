package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Door;
import com.exemplo.paivapack.core.DungeonGrid.Room;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * O caminho até a porta que a chave abre, pelo mapa.
 *
 * @param cells os quadrados, do jogador até o que tem a porta
 * @param rooms quantas salas ainda se atravessa antes dela
 */
public record DoorWay(Door door, List<Cell> cells, int rooms) {
    /** @return nulo se não há porta dessas no mapa, ou se não dá para chegar a ela */
    public static DoorWay of(DungeonGrid grid, Cell me, DoorKey key) { return of(grid, me, key::opens); }

    /** @param wanted que portas servem */
    static DoorWay of(DungeonGrid grid, Cell me, Predicate<Door> wanted) {
        Map<Cell, Cell> from = new HashMap<>();
        Map<Cell, Integer> far = NextRoom.walk(grid, me, from);
        Door to = null;
        Cell end = null;
        for (Door d : grid.doors()) {
            if (!wanted.test(d)) continue;
            for (Cell side : List.of(d.from(), d.to())) {
                Room room = NextRoom.at(grid, side);
                if (!far.containsKey(side) || room == null || room.mark() == DungeonGrid.Mark.CLOSED || end != null && far.get(side) >= far.get(end)) continue;
                to = d;
                end = side;
            }
        }
        if (to == null) return null;
        List<Cell> way = new ArrayList<>();
        int rooms = 0;
        for (Cell c = end; c != null; c = from.get(c)) {
            if (!way.isEmpty() && NextRoom.at(grid, c) != NextRoom.at(grid, way.getFirst())) rooms++;
            way.addFirst(c);
        }
        return new DoorWay(to, way, rooms);
    }

    /** Por onde passar no mundo, em x e z: o meio da passagem entre um quadrado e o seguinte, e a porta no fim. */
    public List<double[]> points() {
        List<double[]> all = new ArrayList<>();
        for (int i = 1; i < cells.size(); i++) {
            Cell a = cells.get(i - 1);
            Cell b = cells.get(i);
            boolean down = a.col() == b.col();
            all.add(middle(new Door(down ? a.row() < b.row() ? a : b : a.col() < b.col() ? a : b, down, (byte) 0)));
        }
        all.add(middle(door));
        return all;
    }

    private static double[] middle(Door d) { return new double[] {d.corner()[0] + 1.5, d.corner()[1] + 1.5}; }
}
