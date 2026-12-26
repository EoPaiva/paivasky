package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.DungeonGrid.Cell;
import java.util.ArrayList;
import java.util.List;

/** Os cantos da sala por onde o jogador ainda não passou: é onde estão os mobs que faltam, quando nenhum está à vista. */
public final class Corners {
    private static final double SEEN = 9;
    private static final int[] AT = {8, 23};
    private List<Cell> room = List.of();
    private final List<double[]> left = new ArrayList<>();

    /** @return os que faltam, {x, z} */
    public List<double[]> left(List<Cell> cells, double x, double z) {
        if (!cells.equals(room)) {
            room = List.copyOf(cells);
            left.clear();
            for (Cell c : cells) for (int dx : AT) for (int dz : AT) {
                left.add(new double[] {Trail.WORLD + c.col() * Trail.SIDE + dx, Trail.WORLD + c.row() * Trail.SIDE + dz});
            }
        }
        left.removeIf(p -> Math.hypot(p[0] - x, p[1] - z) < SEEN);
        return List.copyOf(left);
    }
}
