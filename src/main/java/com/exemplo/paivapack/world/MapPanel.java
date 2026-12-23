package com.exemplo.paivapack.world;

import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;

/** Um mapa quadrado visto de cima, com o jogador no lugar certo e pontos numerados na ordem das linhas do painel. */
abstract class MapPanel extends Panel {
    private static final float SIZE = 184;
    private double[] me;

    MapPanel(String id, String name, BooleanSupplier on, Supplier<List<Row>> live, Supplier<List<Row>> sample) {
        super(id, name, name, Stack.Side.LEFT, on, live, sample);
    }

    abstract boolean here();

    /** De 0 a 1 no mapa. */
    abstract double across(double x);

    abstract double down(double z);

    /** Pares de 0 a 1, na ordem das linhas. */
    abstract Iterable<double[]> points();

    /** O que fica embaixo dos pontos. */
    void ground(Ink ink, float x, float y, float size) { }

    /** O jogador anda: o mapa muda mesmo com as linhas iguais. */
    @Override
    protected boolean moved() {
        var player = Minecraft.getInstance().player;
        if (player == null || !here()) return false;
        double[] now = {Math.round(across(player.getX()) * SIZE), Math.round(down(player.getZ()) * SIZE), Math.round(player.getYRot() / 5) * 5};
        if (Arrays.equals(now, me)) return false;
        me = now;
        return true;
    }

    @Override
    protected float extra() { return SIZE + 6; }

    @Override
    protected void drawExtra(Ink ink, float x, float y, float u) {
        float size = SIZE * u;
        y += 6 * u;
        ink.round(x, y, size, size, 14 * u, Colors.argb(0.38, Colors.BLACK));
        ink.ring(x, y, size, size, 14 * u, 1, Colors.argb(0.3, Colors.WHITE));
        ground(ink, x, y, size);
        Type label = Style.LABEL.at(u);
        int i = 0;
        for (double[] p : points()) {
            String number = "" + ++i;
            ink.shaded(label, number, x + (float) p[0] * size - label.width(number) / 2, y + (float) p[1] * size + 5 * u, 0xFFFFFFFF);
        }
        if (me == null) return;
        float px = x + (float) me[0] * u;
        float py = y + (float) me[1] * u;
        double turn = Math.toRadians(me[2]);
        ink.line(px, py, px - (float) Math.sin(turn) * 12 * u, py + (float) Math.cos(turn) * 12 * u, 2 * u, Colors.argb(1, Colors.MOON));
        ink.round(px - 4 * u, py - 4 * u, 8 * u, 8 * u, 4 * u, Colors.argb(1, Colors.MOON));
    }
}
