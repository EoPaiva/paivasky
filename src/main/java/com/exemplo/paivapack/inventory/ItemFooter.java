package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Atlas;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;

/**
 * O fim da descrição de um item: os preços em letra grande e o resto em uma tabela, com o valor sempre encostado na direita. As medidas são em
 * pontos reais da tela, e o desenho só é refeito quando o texto ou a largura mudam.
 */
final class ItemFooter implements ClientTooltipComponent {
    /** A descrição do jogo cresce com a escala da interface, e este pedaço acompanha. */
    private static final float PER_GUI = 0.42F;
    private static final float LINE = 22;
    private static final float BIG = 50;
    private static final float TOP = 15;
    private static final float APART = 30;
    private static final int SOFT = 0xA8A8A8;

    private final Ink ink = new Ink();
    private List<Row> rows = List.of();
    private float s;
    private int gui;
    private int generation = -1;
    private float wide;
    private float tall;
    private int drawnWidth;

    /** @return este mesmo rodapé, com estas linhas */
    ItemFooter with(List<Row> next) {
        int now = Minecraft.getInstance().getWindow().getGuiScale();
        if (next.equals(rows) && now == gui && generation == Atlas.generation()) return this;
        rows = List.copyOf(next);
        gui = now;
        s = Math.max(Ink.scale(), gui * PER_GUI);
        generation = Atlas.generation();
        drawnWidth = -1;
        measure();
        return this;
    }

    private void measure() {
        Type name = Style.BODY.at(s);
        Type value = Style.VALUE.at(s);
        float bigs = 0;
        wide = 0;
        tall = TOP * s;
        for (Row r : rows) {
            if (r.big()) bigs += Math.max(Style.MARK.at(s).width(r.value()), Style.LABEL.at(s).width(r.label())) + APART * s;
            else {
                wide = Math.max(wide, name.width(r.label()) + (r.value().isEmpty() ? 0 : APART * s + value.width(r.value())));
                tall += LINE * s;
            }
        }
        if (bigs > 0) tall += BIG * s;
        wide = Math.max(wide, bigs - APART * s);
    }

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
        Type name = Style.BODY.at(s);
        Type value = Style.VALUE.at(s);
        Type small = Style.LABEL.at(s);
        Type large = Style.MARK.at(s);
        ink.start();
        ink.rect(0, 5 * s, width, Math.max(1, Math.round(s)), Colors.argb(0.16, Colors.WHITE));
        float y = TOP * s;
        float x = 0;
        for (Row r : rows) {
            if (!r.big()) continue;
            ink.text(small, r.label(), x, y + 13 * s, Colors.argb(1, SOFT));
            ink.text(large, r.value(), x, y + 39 * s, Colors.argb(1, r.color()));
            x += Math.max(large.width(r.value()), small.width(r.label())) + APART * s;
        }
        if (x > 0) y += BIG * s;
        for (Row r : rows) {
            if (r.big()) continue;
            float base = y + 15 * s;
            ink.text(name, r.label(), 0, base, Colors.argb(1, r.value().isEmpty() ? r.color() : SOFT));
            if (!r.value().isEmpty()) ink.text(value, r.value(), width - value.width(r.value()), base, Colors.argb(1, r.color()));
            y += LINE * s;
        }
    }
}
