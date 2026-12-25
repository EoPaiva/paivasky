package com.exemplo.paivapack.ui;

import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.util.List;

/** O que as telas de leitura têm em comum: a marca, um título grande, uma linha de apoio e listas finas. */
abstract class PlainScreen extends InkScreen {
    protected boolean tall;
    protected float margin;
    protected float bottom;

    protected PlainScreen() { super("PaivaSky", null); }

    /** @return onde o conteúdo começa */
    protected float header(String title, String under) {
        tall = h / s >= 860;
        margin = (w / s >= 1500 ? 112 : 44) * s;
        bottom = h - (tall ? 60 : 24) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        float base = top + (tall ? 88 : 46) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, title, margin, base, Colors.WHITE);
        float y = base + (tall ? 40 : 26) * s;
        return words(under, margin, y, Math.min(w - 2 * margin, 760 * s)) + (tall ? 24 : 6) * s;
    }

    /** @return a linha de baixo do texto */
    protected float words(String text, float x, float y, float width) {
        if (text.isEmpty()) return y;
        Type body = Style.BODY.at(s);
        for (String l : body.wrap(text, width)) {
            ink.text(body, l, x, y, Colors.argb(1, Colors.DIM));
            y += 25 * s;
        }
        return y;
    }

    protected float head(String text, String value, int color, float x, float y, float width) {
        Type label = Style.LABEL.at(s);
        Type number = Style.VALUE.at(s);
        ink.text(label, label.fit(text, width - number.width(value) - 16 * s), x, y + 12 * s, Colors.argb(1, Colors.DIM));
        ink.text(number, value, x + width - number.width(value), y + 12 * s, Colors.argb(1, color));
        ink.rect(x, y + 24 * s, width, line(), Colors.argb(0.2, Colors.WHITE));
        return y + 50 * s;
    }

    /** @param action nulo quando a linha não leva a lugar nenhum */
    protected void row(String name, String text, int color, String value, int tint, List<String> about, float x, float y, float width, int order, Runnable action) {
        Type body = Style.BODY.at(s);
        Type number = Style.VALUE.at(s);
        boolean over = action != null ? spot(name, x - 8 * s, y - 20 * s, width + 16 * s, 30 * s, action) : over(x - 8 * s, y - 20 * s, width + 16 * s, 30 * s);
        ink.fade(arrive(order));
        if (over) ink.round(x - 8 * s, y - 20 * s, width + 16 * s, 30 * s, 8 * s, Colors.argb(0.08, Colors.WHITE));
        ink.text(body, body.fit(text, width - number.width(value) - 16 * s), x, y, Colors.argb(1, color));
        ink.text(number, value, x + width - number.width(value), y, Colors.argb(1, tint));
        ink.fade(1);
        if (over && !about.isEmpty()) tip(about);
    }
}
