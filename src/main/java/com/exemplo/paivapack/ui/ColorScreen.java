package com.exemplo.paivapack.ui;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import net.minecraft.client.gui.screens.Screen;

/** As telas de escolher cores ficam no fundo preto, sem roxo: é onde a cor aparece como ela é. */
abstract class ColorScreen extends InkScreen {
    protected ColorScreen(String title, Screen parent) { super(title, parent); }

    @Override
    protected boolean night() { return false; }

    @Override
    protected void ground(Ink back, float in) { back.rect(0, 0, w, h, Colors.argb(PaivaPack.config().menuDark * in, Colors.BLACK)); }

    @Override
    protected float box(float x, float y, float width, boolean mine, boolean over) {
        ink.rect(x, y + 34 * s, width, line(), Colors.argb(mine ? 1 : over ? 0.55 : 0.2, Colors.WHITE));
        return 0;
    }

    @Override
    protected boolean pill(String name, String text, float x, float y, float width, float height, boolean on, Runnable action) {
        boolean over = spot(name, x, y, width, height, action);
        if (on) ink.round(x, y, width, height, height / 2, 0xFFFFFFFF);
        else ink.ring(x, y, width, height, height / 2, line(), Colors.argb(over ? 1 : 0.34, Colors.WHITE));
        Type type = Style.LABEL.at(s);
        ink.text(type, text, x + (width - type.width(text)) / 2, y + height / 2 + 4.6F * s, on ? 0xFF000000 : Colors.argb(1, over ? Colors.WHITE : 0xD0D0D0));
        return over;
    }

    @Override
    protected float word(String name, String text, float x, float base, boolean on, Runnable action) {
        Type type = Style.BODY.at(s);
        float width = type.width(text);
        boolean over = spot(name, x - 6 * s, base - 19 * s, width + 12 * s, 27 * s, action);
        ink.text(type, text, x, base, Colors.argb(1, on || over ? Colors.WHITE : Colors.DIM));
        return x + width;
    }

    @Override
    protected void bar(float x, float y, float width, float part, int color, double alpha) {
        float thick = Math.max(2, 2 * s);
        ink.rect(x, y, width, thick, Colors.argb(0.12 * alpha, Colors.WHITE));
        ink.rect(x, y, width * Math.clamp(part, 0, 1), thick, Colors.argb(0.9 * alpha, color));
    }

    @Override
    protected void rail(float x, float top, float bottom, float content) {
        float seen = bottom - top;
        if (content <= seen + 1) return;
        float size = Math.max(30 * s, seen * seen / content);
        ink.rect(x, top, line(), seen, Colors.argb(0.13, Colors.WHITE));
        ink.rect(x, top + (seen - size) * scroll / (content - seen), line(), size, Colors.argb(0.8, Colors.WHITE));
    }
}
