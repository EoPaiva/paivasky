package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Door;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Para quem corre até o sangue: a próxima porta, e em que ordem matar os mobs da sala no caminho dela. */
public final class RushWay {
    private RushWay() { }

    /**
     * A próxima porta trancada no caminho do sangue. Sem a porta do sangue no mapa, a trancada mais perto; sem nenhuma, a da sala mais perto que
     * ninguém abriu.
     *
     * @param shut se esta porta ainda está fechada
     */
    public static DoorWay of(DungeonGrid grid, Cell me, Predicate<Door> shut) {
        BloodWay blood = BloodWay.of(grid, me, shut);
        if (blood != null && !blood.doors().isEmpty()) {
            Door first = blood.doors().getFirst();
            List<Cell> before = new ArrayList<>();
            for (int i = 0; i < blood.cells().size(); i++) {
                Cell c = blood.cells().get(i);
                before.add(c);
                Cell next = i + 1 < blood.cells().size() ? blood.cells().get(i + 1) : null;
                if (next == null || first.from().equals(c) && first.to().equals(next) || first.from().equals(next) && first.to().equals(c)) break;
            }
            return new DoorWay(first, before, 0);
        }
        DoorWay locked = DoorWay.of(grid, me, d -> d.locked() && shut.test(d));
        if (locked != null) return locked;
        NextRoom next = NextRoom.near(grid, me, List.of());
        if (next == null || next.way().size() < 2) return null;
        Cell from = next.way().get(next.way().size() - 2);
        Cell to = next.way().getLast();
        for (Door d : grid.doors()) {
            if (d.from().equals(from) && d.to().equals(to) || d.from().equals(to) && d.to().equals(from)) return new DoorWay(d, next.way().subList(0, next.way().size() - 1), 0);
        }
        return null;
    }

    /** A ordem que anda menos: do jogador, por todos os mobs, até a porta. @param door nulo se não há porta para ir */
    public static int[] order(double[] me, List<double[]> mobs, double[] door) {
        List<DungeonData.Step> steps = new ArrayList<>();
        for (double[] p : mobs) steps.add(step("mob", p));
        if (door != null) steps.add(step("exit", door));
        int[] all = java.util.stream.IntStream.range(0, steps.size()).toArray();
        return java.util.Arrays.stream(RoutePlan.order(steps, all, me[0], me[1], me[2])).filter(i -> i < mobs.size()).toArray();
    }

    private static DungeonData.Step step(String type, double[] p) {
        return new DungeonData.Step(null, null, null, null, null, null, type, new int[] {(int) Math.floor(p[0]), (int) Math.floor(p[1]), (int) Math.floor(p[2])});
    }
}
