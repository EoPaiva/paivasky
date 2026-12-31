package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;

/** Como o jogador quer ver um painel. Sem nenhum ajuste, é o visual normal. */
public final class PanelLook {
    public static final double LEAST = 0.5;
    public static final double MOST = 3;
    /** O fundo mais fechado. */
    public static final double SOLID = 0.95;
    public static final double PAD = 2.5;
    /** Uma cor ou um fundo que segue o normal. */
    public static final int NORMAL = -1;
    public static final int AUTO = 0;
    public static final int LEFT = 1;
    public static final int MIDDLE = 2;
    public static final int RIGHT = 3;

    private static final int ROWS = 200;
    private static final int LONGEST = 128;

    public double size = 1;
    /** De 0 a 0,95, ou {@link #NORMAL} para seguir o de todos. */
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
    /** O espaço entre a borda e o texto. */
    public double pad = 1;
    /** A grossura da linha em volta. */
    public double thick = 1;
    /** A sombra das letras, de 0 a 1, ou {@link #NORMAL} para seguir a de todos. */
    public double shade = NORMAL;
    /** O item antes de cada linha. */
    public boolean icons = true;
    /** 1.234.567 vira 1.2M. */
    public boolean brief;
    /** A ordem que o jogador deu às linhas, pelo nome. As que não estão aqui vêm depois, na ordem de sempre. */
    public List<String> order = new ArrayList<>();
    /** As linhas que não aparecem, pelo nome delas. */
    public List<String> hidden = new ArrayList<>();

    /** Um arquivo editado à mão pode ter qualquer coisa. */
    public PanelLook fix() {
        size = within(size, LEAST, MOST);
        background = background >= 0 ? within(background, 0, SOLID) : NORMAL;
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
        pad = within(pad, 0.3, PAD);
        thick = within(thick, 1, 5);
        shade = shade >= 0 ? within(shade, 0, 1) : NORMAL;
        if (order == null) order = new ArrayList<>();
        order.removeIf(k -> k == null || k.length() > LONGEST);
        if (order.size() > ROWS) order = new ArrayList<>(order.subList(0, ROWS));
        if (hidden == null) hidden = new ArrayList<>();
        hidden.removeIf(k -> k == null || k.length() > LONGEST);
        if (hidden.size() > ROWS) hidden = new ArrayList<>(hidden.subList(0, ROWS)); // cada uma vira uma linha na folha do editor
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
        c.pad = pad;
        c.thick = thick;
        c.shade = shade;
        c.icons = icons;
        c.brief = brief;
        return c;
    }

    /** Nada foi ajustado. */
    public boolean plain() {
        return size == 1 && background < 0 && opacity == 1 && spacing == 1 && width == 1 && title && letters == 1 && head == 1 && corners == 1 && rim == 0 && backColor < 0 && rimColor < 0
                && align == AUTO && titleColor < 0 && nameColor < 0 && valueColor < 0 && hidden.isEmpty()
                && pad == 1 && thick == 1 && shade < 0 && icons && !brief && order.isEmpty();
    }

    /** As mesmas linhas, na ordem do jogador. */
    public <T> List<T> sorted(List<T> rows, java.util.function.Function<T, String> name) {
        if (order.isEmpty()) return rows;
        List<T> all = new ArrayList<>(rows);
        all.sort(java.util.Comparator.comparingInt(r -> {
            int at = order.indexOf(name.apply(r));
            return at < 0 ? Integer.MAX_VALUE : at;
        }));
        return all;
    }

    /** @param now os nomes na ordem em que estão à vista; @param by -1 sobe, 1 desce */
    public void move(List<String> now, String row, int by) {
        List<String> next = new ArrayList<>(now);
        int at = next.indexOf(row);
        if (at < 0) return;
        next.remove(at);
        next.add(Math.clamp(at + by, 0, next.size()), row);
        order = next;
    }

    /** Esquece as linhas que não são destas. */
    void keep(java.util.Collection<String> rows) {
        hidden.retainAll(rows);
        order.retainAll(rows);
    }

    public void show(String row, boolean visible) {
        hidden.remove(row);
        if (!visible) hidden.add(row);
    }
}
