package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Commissions;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.List;

/** Mapa das Dwarven Mines: os lugares das comissões e o jogador. */
final class DwarvenMap extends MapPanel {
    private static final double HALF = 200;
    private static final List<Row> ROWS = new ArrayList<>();
    private static final List<double[]> POINTS = new ArrayList<>();

    static {
        Commissions.places().forEach((name, at) -> {
            ROWS.add(Row.text(ROWS.size() + 1 + "  " + name));
            POINTS.add(new double[] {scale(at[0]), scale(at[2])});
        });
    }

    private DwarvenMap() {
        super("dwarven", "Dwarven Mines", () -> PaivaPack.config().dwarvenMap, () -> inMines() ? ROWS : List.of(), () -> List.of(Row.text("1  Royal Mines")));
    }

    static void register() { Hud.add(new DwarvenMap()); }

    private static boolean inMines() { return SkyBlock.active() && SkyBlock.area().equals("Dwarven Mines"); }

    private static double scale(double v) { return Math.clamp((v + HALF) / (2 * HALF), 0, 1); }

    @Override
    boolean here() { return inMines(); }

    @Override
    double across(double x) { return scale(x); }

    @Override
    double down(double z) { return scale(z); }

    @Override
    Iterable<double[]> points() { return POINTS; }
}
