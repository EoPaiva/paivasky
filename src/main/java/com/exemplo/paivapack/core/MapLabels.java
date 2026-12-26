package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;

/** Onde escrever o nome de cada ponto de um mapa sem um cobrir o outro. */
public final class MapLabels {
    private record Box(double x, double y, double w, double h) {
        boolean hits(Box o) { return x < o.x + o.w && o.x < x + w && y < o.y + o.h && o.y < y + h; }
    }

    private final Box map;
    private final double gap;
    private final List<Box> taken = new ArrayList<>();

    /** @param gap do centro do ponto até o nome */
    public MapLabels(double x, double y, double size, double gap) {
        map = new Box(x, y, size, size);
        this.gap = gap;
    }

    /** Um ponto do mapa. Todos entram antes do primeiro nome. */
    public void dot(double x, double y, double size) { taken.add(new Box(x - size / 2, y - size / 2, size, size)); }

    /** O canto de cima do nome deste ponto: à direita, à esquerda, embaixo ou em cima, no primeiro que está livre. */
    public double[] place(double x, double y, double width, double height) {
        double[][] spots = {{x + gap, y - height / 2}, {x - gap - width, y - height / 2}, {x - width / 2, y + gap}, {x - width / 2, y - gap - height}};
        double[] best = null;
        for (double[] at : spots) {
            Box box = new Box(at[0], at[1], width, height);
            if (box.x < map.x || box.y < map.y || box.x + width > map.x + map.w || box.y + height > map.y + map.h) continue;
            if (best == null) best = at;
            if (taken.stream().anyMatch(box::hits)) continue;
            best = at;
            break;
        }
        if (best == null) best = spots[0];
        taken.add(new Box(best[0], best[1], width, height));
        return best;
    }
}
