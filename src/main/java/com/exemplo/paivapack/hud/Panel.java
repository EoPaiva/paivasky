package com.exemplo.paivapack.hud;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Place;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.paint.Atlas;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Um grupo de informação na tela, só texto. É refeito quando algo muda, nunca a cada quadro. As medidas são em pontos reais da tela. */
public class Panel {
    private static final float PAD_X = 16;
    private static final float PAD_Y = 11;
    private static final float TITLE = 23;
    private static final float LINE = 23;
    private static final float BIG = 45;
    private static final float BAR = 9;
    private static final float GAP = 28;
    private static final float RADIUS = 16;

    final String id;
    final BooleanSupplier on;
    final Stack.Side side;
    private final String portuguese;
    private final String english;
    private final Supplier<List<Row>> live;
    /** O que aparece no editor quando não há nada para mostrar. */
    private final Supplier<List<Row>> sample;
    private List<Row> rows = List.of();
    private String title = "";
    private int width;
    private int height;
    private int left;
    private int top;
    private float measuredAt;
    private int measuredWith = -1;

    /** @param side onde ele fica enquanto o jogador não o move */
    public Panel(String id, String portuguese, String english, Stack.Side side, BooleanSupplier on, Supplier<List<Row>> live,
                 Supplier<List<Row>> sample) {
        this.id = id;
        this.portuguese = portuguese;
        this.english = english;
        this.side = side;
        this.on = on;
        this.live = live;
        this.sample = sample;
    }

    /** Altura a mais, embaixo das linhas, para quem desenha algo próprio. A largura mínima é a mesma. */
    protected float extra() { return 0; }

    /** @param unit quanto vale um ponto do desenho */
    protected void drawExtra(Ink ink, float x, float y, float unit) { }

    /** O que anda a cada quadro, por cima do desenho pronto. */
    protected void over(GuiGraphicsExtractor g) { }

    /** Para quem desenha algo que muda sem mudar as linhas. */
    protected boolean moved() { return false; }

    /** Verdadeiro se o painel mudou e a tela precisa ser remontada. */
    boolean update() { return set(live.get()) | moved(); }

    void showSample() { if (rows.isEmpty()) set(sample.get()); }

    private boolean set(List<Row> next) {
        String name = Words.t(portuguese, english);
        if (next.equals(rows) && name.equals(title)) return false;
        rows = next;
        title = name;
        measuredWith = -1;
        return true;
    }

    public List<Row> rows() { return rows; }

    /** Nulo enquanto o jogador não o move. */
    private Place place() { return PaivaPack.config().panels.get(id); }

    private float unit() { return Ink.scale() * (place() == null ? 1 : (float) place().scale); }

    private void measure() {
        float u = unit();
        if (u == measuredAt && measuredWith == Atlas.generation()) return;
        measuredAt = u;
        measuredWith = Atlas.generation();
        float w = Math.max(Style.LABEL.at(u).width(title), extra() * u);
        float h = PAD_Y * 2 + TITLE + extra();
        Type label = Style.BODY.at(u);
        Type value = Style.VALUE.at(u);
        for (Row r : rows) {
            w = Math.max(w, r.big() ? Style.HERO.at(u).width(r.value()) + 9 * u + label.width(r.label())
                    : label.width(r.label()) + (r.value().isEmpty() ? 0 : GAP * u + value.width(r.value())));
            h += r.big() ? BIG : LINE + (r.bar() < 0 ? 0 : BAR);
        }
        width = Math.round(w + PAD_X * 2 * u);
        height = Math.round(h * u);
    }

    /** Solta o painel da pilha, no lugar em que ele está. */
    Place grab(int screenW, int screenH) {
        return PaivaPack.config().panels.computeIfAbsent(id, k -> {
            Place p = new Place();
            p.move(left, top, screenW, width, screenH, height);
            return p;
        });
    }

    void goHome() { PaivaPack.config().panels.remove(id); }

    void settle(Stack stack, int screenW, int screenH) {
        if (rows.isEmpty()) return;
        measure();
        Place p = place();
        if (p != null) {
            left = p.left(screenW, width);
            top = p.top(screenH, height);
        } else {
            stack.add(width, height);
            left = stack.left();
            top = stack.top();
        }
    }

    int left() { return left; }

    int top() { return top; }

    /** Onde ele acaba, se ocupa o meio do topo da tela; senão zero. */
    float centerEnd(int screenW, int screenH) {
        boolean center = left < screenW * 0.6F && left + width > screenW * 0.4F && top < screenH * 0.3F;
        return center && !rows.isEmpty() ? top + height : 0;
    }

    int width() { return width; }

    int height() { return height; }

    void draw(Ink ink, double background) {
        if (rows.isEmpty()) return;
        float u = measuredAt;
        if (background > 0) ink.round(left, top, width, height, RADIUS * u, Colors.argb(background, Colors.BLACK));
        float x = left + PAD_X * u;
        float right = left + width - PAD_X * u;
        float y = top + PAD_Y * u;
        ink.shaded(Style.LABEL.at(u), title, x, y + 13 * u, Colors.argb(0.82, Colors.WHITE));
        y += TITLE * u;
        Type label = Style.BODY.at(u);
        Type value = Style.VALUE.at(u);
        for (Row r : rows) {
            int color = Colors.argb(1, r.color());
            if (r.big()) {
                float end = ink.shaded(Style.HERO.at(u), r.value(), x, y + 32 * u, color);
                ink.shaded(label, r.label(), end + 9 * u, y + 32 * u, Colors.argb(0.88, Colors.WHITE));
                y += BIG * u;
                continue;
            }
            boolean alone = r.value().isEmpty();
            ink.shaded(label, r.label(), x, y + 16 * u, alone ? color : Colors.argb(0.88, Colors.WHITE));
            if (!alone) ink.shaded(value, r.value(), right - value.width(r.value()), y + 16 * u, color);
            y += LINE * u;
            if (r.bar() < 0) continue;
            int thick = Math.max(2, Math.round(2 * u));
            int line = Math.round(y);
            ink.rect(x, line + 1, right - x, thick, Colors.argb(0.35, Colors.BLACK));
            ink.rect(x, line, right - x, thick, Colors.argb(0.28, Colors.WHITE));
            ink.rect(x, line, (right - x) * (float) Math.clamp(r.bar(), 0, 1), thick, color);
            y += BAR * u;
        }
        if (extra() > 0) drawExtra(ink, x, y, u);
    }
}
