package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Como o jogador quer ver um painel. Sem nenhum ajuste, é o visual normal. */
public final class PanelLook {
    public static final double LEAST = 0.5;
    public static final double MOST = 3;
    /** Uma cor ou um fundo que segue o normal. */
    public static final int NORMAL = -1;
    public static final int AUTO = 0;
    public static final int LEFT = 1;
    public static final int MIDDLE = 2;
    public static final int RIGHT = 3;

    public double size = 1;
    /** De 0 a 0,8, ou {@link #NORMAL} para seguir o de todos. */
    public double background = NORMAL;
    public double opacity = 1;
    public double spacing = 1;
    public double width = 1;
    public boolean title = true;
    /** O tamanho só das letras das linhas, e só do título. */
    public double letters = 1;
    public double head = 1;
    /** Quanto os cantos do fundo são redondos: 0 é reto. */
    public double corners = 1;
    /** A linha em volta, de 0 (sem) a 1. */
    public double rim;
    public int backColor = NORMAL;
    public int rimColor = NORMAL;
    public int align = AUTO;
    public int titleColor = NORMAL;
    public int nameColor = NORMAL;
    public int valueColor = NORMAL;
    /** As linhas que não aparecem, pelo nome delas. */
    public List<String> hidden = new ArrayList<>();

    /** Um arquivo editado à mão pode ter qualquer coisa. */
    public PanelLook fix() {
        size = within(size, LEAST, MOST);
        background = background >= 0 ? within(background, 0, 0.8) : NORMAL;
        opacity = within(opacity, 0.2, 1);
        spacing = within(spacing, 0.7, 1.6);
        width = within(width, 0.5, 2);
        letters = within(letters, 0.6, 1.8);
        head = within(head, 0.6, 2.5);
        corners = within(corners, 0, 2);
        rim = within(rim, 0, 1);
        backColor = color(backColor);
        rimColor = color(rimColor);
        if (align < AUTO || align > RIGHT) align = AUTO;
        titleColor = color(titleColor);
        nameColor = color(nameColor);
        valueColor = color(valueColor);
        if (hidden == null) hidden = new ArrayList<>();
        hidden.removeIf(Objects::isNull);
        return this;
    }

    static double within(double value, double least, double most) { return Double.isFinite(value) ? Math.clamp(value, least, most) : 1; }

    static int color(int rgb) { return rgb < 0 ? NORMAL : rgb & 0xFFFFFF; }

    public void zoom(int steps) { size = Math.clamp(Math.round((size + steps * 0.1) * 10) / 10.0, LEAST, MOST); }

    /** O mesmo visual para outro painel; as linhas escondidas são de cada um. */
    public PanelLook copy() {
        PanelLook c = new PanelLook();
        c.size = size;
        c.background = background;
        c.opacity = opacity;
        c.spacing = spacing;
        c.width = width;
        c.title = title;
        c.letters = letters;
        c.head = head;
        c.corners = corners;
        c.rim = rim;
        c.backColor = backColor;
        c.rimColor = rimColor;
        c.align = align;
        c.titleColor = titleColor;
        c.nameColor = nameColor;
        c.valueColor = valueColor;
        return c;
    }

    /** Nada foi ajustado. */
    public boolean plain() {
        return size == 1 && background < 0 && opacity == 1 && spacing == 1 && width == 1 && title && letters == 1 && head == 1 && corners == 1 && rim == 0 && backColor < 0 && rimColor < 0
                && align == AUTO && titleColor < 0 && nameColor < 0 && valueColor < 0 && hidden.isEmpty();
    }

    public void show(String row, boolean visible) {
        hidden.remove(row);
        if (!visible) hidden.add(row);
    }
}
