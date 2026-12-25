package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.DungeonGrid;
import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Mark;
import com.exemplo.paivapack.core.MapLook;
import com.exemplo.paivapack.core.MapLook.Part;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Type;
import java.util.function.Function;
import net.minecraft.world.level.material.MapColor;

/**
 * O desenho do mapa da dungeon: salas, portas e sinais.
 *
 * @param unit quantos pixels tem um ponto do mapa
 */
public record GridPaint(Ink ink, float x, float y, float unit, DungeonGrid grid, MapLook look) {
    /** Letra menor que isto ninguém lê. */
    private static final int LEAST = 7;

    /** Onde um ponto do mapa cai na tela, quando ele está girado ou aproximado. */
    interface Spot {
        float[] at(float px, float py);
    }

    /** Com as cores e as medidas que o jogador escolheu. */
    public GridPaint(Ink ink, float x, float y, float unit, DungeonGrid grid) { this(ink, x, y, unit, grid, PaivaPack.config().map); }

    /** @param text o que escrever no meio de cada sala ainda sem sinal */
    public void all(Type type, Function<DungeonGrid.Room, String> text) {
        blocks();
        signs(type, text, (px, py) -> new float[] {x + px * unit, y + py * unit});
    }

    /** Só as salas e as portas. */
    void blocks() {
        int room = grid.room();
        int step = grid.step();
        float thick = Math.min(room, (float) look.doors);
        for (DungeonGrid.Door d : grid.doors()) {
            if (!look.closed && d.color() == DungeonGrid.UNKNOWN) continue; // as trancadas aparecem sempre
            float side = (room - thick) / 2F;
            float dx = grid.left() + d.from().col() * step + (d.down() ? side : room);
            float dy = grid.top() + d.from().row() * step + (d.down() ? room : side);
            block(dx, dy, d.down() ? thick : step - room, d.down() ? step - room : thick, 0, Colors.argb(look.rooms, color(d.color())));
        }
        for (DungeonGrid.Room r : grid.rooms()) if (shows(r)) room(r);
    }

    /** O que está escrito em cada sala, sempre de pé. */
    void signs(Type type, Function<DungeonGrid.Room, String> text, Spot spot) {
        for (DungeonGrid.Room r : grid.rooms()) if (shows(r)) sign(r, type, text.apply(r), spot);
    }

    private boolean shows(DungeonGrid.Room r) { return look.closed || r.mark() != Mark.CLOSED || ahead(r); }

    /** Ninguém abriu ainda, mas já se sabe o que é. */
    private static boolean ahead(DungeonGrid.Room r) { return r.mark() == Mark.CLOSED && r.color() != DungeonGrid.UNKNOWN; }

    private void room(DungeonGrid.Room r) {
        boolean done = look.dimDone && (r.mark() == Mark.DONE || r.mark() == Mark.PERFECT);
        double strong = done ? look.rooms * 0.35 : ahead(r) ? look.rooms * look.ahead : look.rooms;
        int color = Colors.argb(strong, color(r.color()));
        // Com a sala transparente as partes não podem se cobrir: a emenda ficaria mais forte
        float round = strong < 1 && r.cells().size() > 1 ? 0 : (float) look.corners;
        int room = grid.room();
        int gap = grid.step() - room;
        for (Cell c : r.cells()) {
            float cx = grid.left() + c.col() * grid.step();
            float cy = grid.top() + c.row() * grid.step();
            block(cx, cy, room, room, round, color);
            boolean right = r.cells().contains(new Cell(c.col() + 1, c.row()));
            boolean down = r.cells().contains(new Cell(c.col(), c.row() + 1));
            // Entra um pouco em cada quadrado, para cobrir os cantos redondos
            if (right) block(cx + room - round, cy, gap + 2 * round, room, 0, color);
            if (down) block(cx, cy + room - round, room, gap + 2 * round, 0, color);
            if (right && down && r.cells().contains(new Cell(c.col() + 1, c.row() + 1))) {
                block(cx + room - round, cy + room - round, gap + 2 * round, gap + 2 * round, 0, color);
            }
        }
    }

    /** Medidas inteiras, para as partes de uma sala encostarem sem emenda. */
    void block(float bx, float by, float w, float h, float round, int argb) {
        int left = Math.round(x + bx * unit);
        int top = Math.round(y + by * unit);
        int width = Math.round(x + (bx + w) * unit) - left;
        int height = Math.round(y + (by + h) * unit) - top;
        if (round > 0) ink.round(left, top, width, height, round * unit, argb);
        else ink.rect(left, top, width, height, argb);
    }

    private void sign(DungeonGrid.Room r, Type type, String text, Spot spot) {
        if (text.isEmpty() && (r.color() == DungeonGrid.ENTRANCE || r.color() == DungeonGrid.BLOOD && r.mark() == Mark.NONE)) return;
        float[] at = r.center();
        float[] middle = spot.at(grid.left() + at[0] * grid.step() + grid.room() / 2F, grid.top() + at[1] * grid.step() + grid.room() / 2F);
        float cx = middle[0];
        float cy = middle[1];
        int color = switch (r.mark()) {
            case PERFECT -> Colors.argb(1, look.color(Part.PERFECT));
            case FAILED -> Colors.argb(1, look.color(Part.FAILED));
            case DONE -> Colors.argb(1, look.color(Part.CLEARED));
            default -> Colors.argb(0.7, Colors.WHITE);
        };
        if (!text.isEmpty()) {
            String[] lines = text.split("\n");
            float[] room = space(r);
            float widest = 0;
            for (String line : lines) widest = Math.max(widest, type.width(line));
            // O mesmo tamanho para todas: o que cabe em um quadrado com um nome comum. Só o nome mais largo que a sala fica menor
            if (lines.length > 1 || widest > room[0]) type = type.within((grid.step() - 5) * unit, type.width("Entrance"), LEAST);
            widest = 0;
            for (String line : lines) widest = Math.max(widest, type.width(line));
            type = type.within(room[0], widest, LEAST);
            type = type.within(room[1], lines.length * type.width("0") * 1.75F, LEAST);
            float tall = type.width("0") * 1.75F;
            float base = cy + type.width("0") * 0.6F - (lines.length - 1) * tall / 2;
            for (String line : lines) {
                ink.shaded(type, line, cx - type.width(line) / 2, base, color);
                base += tall;
            }
            return;
        }
        if (!look.marks) return;
        float size = unit * (float) look.signSize;
        float m = 3.2F * size;
        float thick = Math.max(2, 1.5F * size);
        if (r.mark() == Mark.FAILED) {
            ink.line(cx - m, cy - m, cx + m, cy + m, thick, color);
            ink.line(cx - m, cy + m, cx + m, cy - m, thick, color);
        } else if (r.mark() == Mark.DONE || r.mark() == Mark.PERFECT) {
            ink.line(cx - m * 1.1F, cy + m * 0.1F, cx - m * 0.25F, cy + m * 0.9F, thick, color);
            ink.line(cx - m * 0.25F, cy + m * 0.9F, cx + m * 1.2F, cy - m * 0.8F, thick, color);
        }
    }

    /** Quanto cabe em volta do meio da sala, em pontos da tela: o quadro inteiro, ou só o canto das salas em L. */
    private float[] space(DungeonGrid.Room r) {
        float[] at = r.center();
        int wide = 1;
        int tall = 1;
        for (Cell c : r.cells()) {
            wide = Math.max(wide, Math.round(2 * Math.abs(c.col() - at[0])) + 1);
            tall = Math.max(tall, Math.round(2 * Math.abs(c.row() - at[1])) + 1);
        }
        if (r.cells().size() < wide * tall) wide = tall = 1; // em L
        return new float[] {(wide * grid.step() - 5) * unit, (tall * grid.step() - 5) * unit};
    }

    /** O contorno de uma sala inteira, sem riscos no meio dela. */
    public void outline(DungeonGrid.Room room, float thick, int argb) { outline(ink, grid, room, (px, py) -> new float[] {x + px * unit, y + py * unit}, thick, argb); }

    static void outline(Ink ink, DungeonGrid grid, DungeonGrid.Room room, Spot spot, float thick, int argb) {
        float side = grid.room();
        float gap = grid.step() - grid.room();
        for (Cell c : room.cells()) {
            boolean right = room.cells().contains(new Cell(c.col() + 1, c.row()));
            boolean left = room.cells().contains(new Cell(c.col() - 1, c.row()));
            boolean down = room.cells().contains(new Cell(c.col(), c.row() + 1));
            boolean up = room.cells().contains(new Cell(c.col(), c.row() - 1));
            float x0 = grid.left() + c.col() * grid.step();
            float y0 = grid.top() + c.row() * grid.step();
            // Onde a sala continua não há borda, e a borda de cima e a de baixo atravessam o vão
            if (!up) edge(ink, spot, x0, y0, x0 + side + (right ? gap : 0), y0, thick, argb);
            if (!down) edge(ink, spot, x0, y0 + side, x0 + side + (right ? gap : 0), y0 + side, thick, argb);
            if (!left) edge(ink, spot, x0, y0, x0, y0 + side + (down ? gap : 0), thick, argb);
            if (!right) edge(ink, spot, x0 + side, y0, x0 + side, y0 + side + (down ? gap : 0), thick, argb);
        }
    }

    private static void edge(Ink ink, Spot spot, float x0, float y0, float x1, float y1, float thick, int argb) {
        float[] a = spot.at(x0, y0);
        float[] b = spot.at(x1, y1);
        ink.line(a[0], a[1], b[0], b[1], thick, argb);
    }

    int color(byte map) {
        int chosen = look.color(map);
        return chosen >= 0 ? chosen : MapColor.getColorFromPackedId(map) & 0xFFFFFF;
    }
}
