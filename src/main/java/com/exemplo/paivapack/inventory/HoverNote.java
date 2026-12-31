package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Size;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Kit;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** A nota ao lado do mouse, nas listas que o mod põe em volta do inventário: nome, tipo, números e o que o clique faz. */
final class HoverNote {
    private static final Ink ink = new Ink();

    private HoverNote() { }

    /** @param left verdadeiro para a nota abrir para a esquerda do mouse, que está em pontos reais da tela */
    static void draw(GuiGraphicsExtractor g, String title, int color, String kind, List<Row> lines, List<String> hints, float mx, float my, boolean left) {
        var window = Minecraft.getInstance().getWindow();
        float s = Math.max(Ink.scale(), window.getGuiScale() * 0.42F) * (float) PaivaPack.config().size(Size.TOOLTIPS);
        Type name = Style.ROW.at(s);
        Type label = Style.BODY.at(s);
        Type value = Style.VALUE.at(s);
        Type hint = Style.LABEL.at(s);
        float wide = Math.max(name.width(title), label.width(kind));
        for (Row r : lines) wide = Math.max(wide, label.width(r.label()) + (r.value().isEmpty() ? 0 : 30 * s + value.width(r.value())));
        for (String h : hints) wide = Math.max(wide, hint.width(h));
        float boxW = wide + 28 * s;
        float boxH = (62 + (lines.isEmpty() ? 0 : 10) + lines.size() * 22 + (hints.isEmpty() ? 0 : 12 + hints.size() * 20)) * s;
        float x = left ? Math.max(4, mx - boxW - 14 * s) : Math.clamp(mx + 14 * s, 4, Math.max(4, window.getWidth() - boxW - 4));
        float y = Math.clamp(my - 14 * s, 4, Math.max(4, window.getHeight() - boxH - 4));
        ink.start();
        if (Kit.themed()) Kit.card(ink, x, y, boxW, boxH, 10 * s, 0.96);
        else ink.round(x, y, boxW, boxH, 10 * s, 0xF2161616);
        if (!Kit.themed()) ink.ring(x, y, boxW, boxH, 10 * s, Math.max(1, Math.round(s)), Colors.argb(0.16, Colors.WHITE));
        ink.text(name, title, x + 14 * s, y + 28 * s, Colors.argb(1, color));
        ink.text(label, kind, x + 14 * s, y + 49 * s, Colors.argb(1, Colors.DIM));
        float base = y + 81 * s;
        for (Row r : lines) {
            ink.text(label, r.label(), x + 14 * s, base, Colors.argb(1, 0xBDBDBD));
            ink.text(value, r.value(), x + boxW - 14 * s - value.width(r.value()), base, Colors.argb(1, r.color()));
            base += 22 * s;
        }
        base = y + boxH - (12 + (hints.size() - 1) * 20) * s;
        for (String h : hints) {
            ink.text(hint, h, x + 14 * s, base, Colors.argb(1, 0x9A9A9A));
            base += 20 * s;
        }
        g.nextStratum();
        ink.show(g);
    }
}
