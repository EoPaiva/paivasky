package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Size;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.ItemSheet.Cell;
import com.exemplo.paivapack.inventory.ItemSheet.Group;
import com.exemplo.paivapack.paint.Atlas;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;

/**
 * O fim da descrição de um item: os números principais em colunas, com uma linha pequena que explica cada um, e o resto em grupos separados por
 * linhas finas. As medidas são em pontos reais da tela, e o desenho só é refeito quando o texto ou a largura mudam.
 */
final class ItemFooter implements ClientTooltipComponent {
    /** A descrição do jogo cresce com a escala da interface, e este pedaço acompanha. */
    private static final float PER_GUI = 0.42F;
    private static final float TOP = 5;
    private static final float PAD = 12;
    private static final float CELL = 41;
    private static final float NOTE = 15;
    private static final float TITLE = 22;
    private static final float LINE = 20;
    private static final float APART = 34;
    /** Dois grupos só ficam lado a lado se couberem nesta largura. */
    private static final float ROOM = 560;
    private static final int SOFT = 0xA8A8A8;
    private static final int FAINT = 0x7C7C7C;

    private final Ink ink = new Ink();
    private ItemSheet sheet = ItemSheet.EMPTY;
    /** Um ou dois grupos por faixa. */
    private final List<List<Group>> bands = new ArrayList<>();
    private float s;
    private int gui;
    private int generation = -1;
    private float wide;
    private float tall;
    private int drawnWidth;

    /** @return este mesmo rodapé, com este conteúdo */
    ItemFooter with(ItemSheet next) {
        int now = Minecraft.getInstance().getWindow().getGuiScale();
        float size = Math.max(Ink.scale(), now * PER_GUI) * (float) PaivaPack.config().size(Size.TOOLTIPS);
        if (next.equals(sheet) && now == gui && size == s && generation == Atlas.generation()) return this;
        sheet = next;
        gui = now;
        s = size;
        generation = Atlas.generation();
        drawnWidth = -1;
        measure();
        return this;
    }

    /** Quatro números ficam em duas filas; até três cabem em uma. */
    private int across() { return sheet.cells().size() == 4 ? 2 : Math.min(3, sheet.cells().size()); }

    private boolean noted(int first) {
        for (int i = first; i < Math.min(first + across(), sheet.cells().size()); i++) if (!sheet.cells().get(i).note().isEmpty()) return true;
        return false;
    }

    private void measure() {
        Type name = Style.BODY.at(s);
        Type value = Style.VALUE.at(s);
        Type small = Style.LABEL.at(s);
        Type large = Style.MARK.at(s);
        wide = 0;
        tall = TOP * s;
        if (!sheet.cells().isEmpty()) {
            float cell = 0;
            for (Cell c : sheet.cells()) cell = Math.max(cell, Math.max(large.width(c.value()), Math.max(small.width(c.label()), small.width(c.note()))));
            wide = cell * across() + APART * s * (across() - 1);
            for (int i = 0; i < sheet.cells().size(); i += across()) tall += (PAD + CELL + (noted(i) ? NOTE : 0)) * s;
        }
        bands.clear();
        List<Group> all = sheet.groups();
        for (int i = 0; i < all.size(); i++) {
            Group g = all.get(i);
            Group next = i + 1 < all.size() ? all.get(i + 1) : null;
            float own = width(g, name, value, small);
            float pair = next == null || g.columns() > 1 || next.columns() > 1 || g.title().isEmpty() ? Float.MAX_VALUE
                    : 2 * Math.max(own, width(next, name, value, small)) + APART * s;
            boolean two = pair <= ROOM * s;
            bands.add(two ? List.of(g, next) : List.of(g));
            if (two) i++;
            wide = Math.max(wide, two ? pair : own);
            tall += (2 * PAD + (g.title().isEmpty() ? 0 : TITLE) + (two ? Math.max(g.lines(), next.lines()) : g.lines()) * LINE) * s;
        }
        if (last()) {
            tall += (PAD + 24) * s;
            wide = Math.max(wide, small.width(sheet.hint()) + (sheet.hint().isEmpty() ? 0 : APART * s) + small.width(sheet.fresh()));
        }
    }

    private float width(Group g, Type name, Type value, Type small) {
        float column = 0;
        for (Row r : g.rows()) column = Math.max(column, name.width(r.label()) + (r.value().isEmpty() ? 0 : APART * s * 0.6F + value.width(r.value())));
        return Math.max(column * g.columns() + APART * s * (g.columns() - 1), g.title().isEmpty() ? 0 : small.width(g.title()) + APART * s + small.width(g.side()));
    }

    private boolean last() { return !sheet.hint().isEmpty() || !sheet.fresh().isEmpty(); }

    @Override
    public int getHeight(Font font) { return (int) Math.ceil(tall / gui); }

    @Override
    public int getWidth(Font font) { return (int) Math.ceil(wide / gui); }

    @Override
    public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor g) {
        if (drawnWidth != width || generation != Atlas.generation()) {
            drawnWidth = width;
            draw(width * gui);
            generation = Atlas.generation();
        }
        g.pose().pushMatrix().translate(x, y);
        ink.show(g);
        g.pose().popMatrix();
    }

    private void draw(float width) {
        ink.start(Size.TOOLTIPS);
        float y = TOP * s;
        if (!sheet.cells().isEmpty()) y = cells(width, y);
        for (List<Group> band : bands) {
            if (y > TOP * s) y += PAD * s; // o primeiro grupo já encosta na descrição
            rule(width, y);
            y += PAD * s;
            float step = (width + APART * s) / band.size();
            float end = y;
            for (int i = 0; i < band.size(); i++) end = Math.max(end, group(band.get(i), i * step, step - APART * s, y));
            y = end;
        }
        if (!last()) return;
        y += PAD * s;
        rule(width, y);
        Type small = Style.LABEL.at(s);
        ink.text(small, sheet.hint(), 0, y + 20 * s, Colors.argb(1, FAINT));
        ink.text(small, sheet.fresh(), width - small.width(sheet.fresh()), y + 20 * s, Colors.argb(1, FAINT));
    }

    private void rule(float width, float y) { ink.rect(0, y, width, Math.max(1, Math.round(s)), Colors.argb(0.14, Colors.WHITE)); }

    private float cells(float width, float y) {
        Type small = Style.LABEL.at(s);
        Type large = Style.MARK.at(s);
        rule(width, y);
        float step = (width + APART * s) / across();
        for (int i = 0; i < sheet.cells().size(); i++) {
            int at = i % across();
            Cell c = sheet.cells().get(i);
            float x = at * step;
            ink.text(small, c.label(), x, y + (PAD + 10) * s, Colors.argb(1, SOFT));
            ink.text(large, c.value(), x, y + (PAD + 37) * s, Colors.argb(1, c.color()));
            if (!c.note().isEmpty()) ink.text(small, c.note(), x, y + (PAD + 53) * s, Colors.argb(1, c.noteColor()));
            if (at == across() - 1 || i == sheet.cells().size() - 1) y += (PAD + CELL + (noted(i - at) ? NOTE : 0)) * s;
        }
        return y;
    }

    private float group(Group g, float left, float width, float y) {
        Type name = Style.BODY.at(s);
        Type value = Style.VALUE.at(s);
        Type small = Style.LABEL.at(s);
        if (!g.title().isEmpty()) {
            ink.text(small, g.title(), left, y + 10 * s, Colors.argb(1, Colors.WHITE));
            ink.text(small, g.side(), left + width - small.width(g.side()), y + 10 * s, Colors.argb(1, SOFT));
            y += TITLE * s;
        }
        float step = (width + APART * s) / g.columns();
        for (int i = 0; i < g.rows().size(); i++) { // de cima para baixo, depois a coluna seguinte
            Row r = g.rows().get(i);
            float x = left + i / g.lines() * step;
            float base = y + (i % g.lines() * LINE + 12) * s;
            ink.text(name, r.label(), x, base, Colors.argb(1, r.value().isEmpty() ? r.color() : SOFT));
            if (!r.value().isEmpty()) ink.text(value, r.value(), x + step - APART * s - value.width(r.value()), base, Colors.argb(1, r.color()));
        }
        return y + g.lines() * LINE * s;
    }
}
