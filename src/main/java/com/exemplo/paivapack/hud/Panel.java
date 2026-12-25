package com.exemplo.paivapack.hud;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.PanelLook;
import com.exemplo.paivapack.core.Place;
import com.exemplo.paivapack.core.Size;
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
    /** Toda pilha tem pelo menos esta largura, e ela cresce aos saltos: um número que muda não faz o painel tremer. */
    private static final float LEAST = 216;
    private static final float STEP = 24;
    /** Um texto maior que isto não alarga os vizinhos. */
    private static final float MOST = 384;

    private static float fit = 1;

    final String id;
    final BooleanSupplier on;
    final Stack.Side side;
    private final String portuguese;
    private final String english;
    private final Supplier<List<Row>> live;
    /** O que aparece no editor quando não há nada para mostrar. */
    private final Supplier<List<Row>> sample;
    private List<Row> rows = List.of();
    /** As que o jogador não escondeu. */
    private List<Row> kept = List.of();
    private String title = "";
    private int natural;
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

    /** Quanto o texto começa mais para dentro, para caber um desenho antes dele. */
    protected float indent() { return 0; }

    /** Altura a mais, embaixo das linhas, para quem desenha algo próprio. A largura mínima é a mesma. */
    protected float extra() { return 0; }

    /** @param unit quanto vale um ponto do desenho */
    protected void drawExtra(Ink ink, float x, float y, float unit) { }

    /** O que anda a cada quadro, por cima do desenho pronto. */
    protected void over(GuiGraphicsExtractor g) { }

    /** Para quem desenha algo que muda sem mudar as linhas. */
    protected boolean moved() { return false; }

    /** Linhas que o jogador não quer ver. */
    protected boolean skips(Row row) { return look().hidden.contains(row.label()); }

    /** As linhas têm nome fixo, e cada uma pode ser escondida. */
    protected boolean named() { return true; }

    /** Ajustes que só este painel tem, na folha do editor. */
    protected void settings(Sheet to) { }

    /** Devolve ao normal o que {@link #settings} mostra. */
    protected void forget() { }

    PanelLook look() { return PaivaPack.config().seen(id); }

    String name() { return Words.t(portuguese, english); }

    /** Nada para desenhar agora. */
    boolean empty() { return rows.isEmpty() || kept.isEmpty() && extra() <= 0; }

    /** Verdadeiro se o painel mudou e a tela precisa ser remontada. */
    boolean update() { return set(live.get()) | moved(); }

    void showSample() {
        if (rows.isEmpty() && set(sample.get())) moved();
    }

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

    /** O tamanho dos painéis empilhados: menor que 1 só quando não cabem todos na tela. */
    static void fit(float size) { fit = size; }

    private float unit() { return Ink.scale(Size.PANELS) * (float) look().size * (place() == null ? fit : 1); }

    private void measure() {
        float u = unit();
        if (u == measuredAt && measuredWith == Atlas.generation()) return;
        measuredAt = u;
        measuredWith = Atlas.generation();
        PanelLook look = look();
        kept = rows.stream().filter(r -> !skips(r)).toList();
        float l = u * (float) look.letters;
        float grow = (float) look.letters;
        float w = Math.max(look.title ? Style.LABEL.at(u * (float) look.head).width(title) : 0, extra() * u);
        float h = PAD_Y * 2 + extra();
        float line = (float) look.spacing;
        if (look.title) h += TITLE * line * (float) look.head;
        Type label = Style.BODY.at(l);
        Type value = Style.VALUE.at(l);
        for (Row r : kept) {
            w = Math.max(w, r.big() ? Style.HERO.at(l).width(r.value()) + 9 * u + label.width(r.label())
                    : label.width(r.label()) + (r.value().isEmpty() ? 0 : GAP * u + value.width(r.value())));
            h += r.big() ? BIG * line * grow : LINE * line * grow + (r.bar() < 0 ? 0 : BAR);
        }
        float needs = w / u + indent() + PAD_X * 2;
        // Mais estreito só até onde as linhas cabem
        float wide = (float) (Math.ceil(Math.max(LEAST, needs) / STEP) * STEP * look.width);
        natural = Math.round(Math.max(needs, wide) * u);
        width = natural;
        height = Math.round(h * u);
    }

    /** A largura que ele pede à pilha; zero se está fora dela, vazio se é largo demais para os outros o seguirem, ou se foi o jogador que o alargou. */
    int asks() {
        if (rows.isEmpty() || place() != null) return 0;
        measure();
        if (empty()) return 0;
        return natural > MOST * unit() || look().size > 1 || look().width > 1 ? 0 : natural;
    }

    /** Está à vista e na pilha: o jogador não o moveu. */
    boolean stacked() { return !empty() && place() == null; }

    /** Solta o painel da pilha, no lugar em que ele está. */
    Place grab(int screenW, int screenH) {
        return PaivaPack.config().panels.computeIfAbsent(id, k -> {
            Place p = new Place();
            p.move(left, top, screenW, width, screenH, height);
            return p;
        });
    }

    void goHome() { PaivaPack.config().panels.remove(id); }

    /** @param shared a largura de todos os painéis desta pilha, para os títulos e os números ficarem na mesma linha */
    void settle(Stack stack, int shared, int screenW, int screenH) {
        if (rows.isEmpty()) return;
        measure();
        if (empty()) return;
        Place p = place();
        // Quem escolheu a largura ou o tamanho deste não quer que os vizinhos mandem nele
        width = p != null || look().width != 1 || look().size != 1 ? natural : Math.max(natural, shared);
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
        return center && !empty() ? top + height : 0;
    }

    int width() { return width; }

    int height() { return height; }

    /** @param strength 1 é o normal; menos, no editor, para os que não estão sendo mexidos */
    void draw(Ink ink, float strength) {
        if (empty()) return;
        PanelLook look = look();
        float u = measuredAt;
        ink.fade(strength * (float) look.opacity);
        double background = look.background < 0 ? PaivaPack.config().panelBackground : look.background;
        float radius = RADIUS * (float) look.corners * u;
        if (background > 0) ink.round(left, top, width, height, radius, Colors.argb(background, Math.max(Colors.BLACK, look.backColor)));
        if (look.rim > 0) ink.ring(left, top, width, height, radius, Math.max(1, Math.round(u)), Colors.argb(look.rim, look.rimColor < 0 ? Colors.WHITE : look.rimColor));
        float x = left + (PAD_X + indent()) * u;
        float right = left + width - PAD_X * u;
        float y = top + PAD_Y * u;
        float line = (float) look.spacing;
        // No meio do alto da tela, o texto também fica no meio
        int align = look.align != PanelLook.AUTO ? look.align : side == Stack.Side.TOP && place() == null ? PanelLook.MIDDLE : PanelLook.LEFT;
        int names = look.nameColor < 0 ? Colors.argb(0.88, Colors.WHITE) : Colors.argb(1, look.nameColor);
        float l = u * (float) look.letters;
        float big = u * (float) look.head;
        Type small = Style.LABEL.at(big);
        if (look.title) {
            int color = look.titleColor < 0 ? Colors.argb(0.82, Colors.WHITE) : Colors.argb(1, look.titleColor);
            ink.shaded(small, title, begin(align, x, right, small.width(title)), y + 13 * big, color);
            y += TITLE * line * big;
        }
        Type label = Style.BODY.at(l);
        Type value = Style.VALUE.at(l);
        for (Row r : kept) {
            // As cores que avisam algo, como o verde e o vermelho, continuam
            int color = Colors.argb(1, r.color() == Colors.WHITE && look.valueColor >= 0 ? look.valueColor : r.color());
            if (r.big()) {
                Type hero = Style.HERO.at(l);
                float from = begin(align, x, right, hero.width(r.value()) + 9 * u + label.width(r.label()));
                float end = ink.shaded(hero, r.value(), from, y + 32 * l, color);
                ink.shaded(label, r.label(), end + 9 * u, y + 32 * l, names);
                y += BIG * line * l;
                continue;
            }
            boolean alone = r.value().isEmpty();
            ink.shaded(label, r.label(), alone ? begin(align, x, right, label.width(r.label())) : x, y + 16 * l, alone ? color : names);
            if (!alone) ink.shaded(value, r.value(), right - value.width(r.value()), y + 16 * l, color);
            y += LINE * line * l;
            if (r.bar() < 0) continue;
            int thick = Math.max(2, Math.round(2 * u));
            int bar = Math.round(y);
            ink.rect(x, bar + 1, right - x, thick, Colors.argb(0.35, Colors.BLACK));
            ink.rect(x, bar, right - x, thick, Colors.argb(0.28, Colors.WHITE));
            ink.rect(x, bar, (right - x) * (float) Math.clamp(r.bar(), 0, 1), thick, color);
            y += BAR * u;
        }
        if (extra() > 0) drawExtra(ink, x, y, u);
        ink.fade(1);
    }

    private float begin(int align, float x, float right, float wide) {
        return align == PanelLook.MIDDLE ? centered(wide) : align == PanelLook.RIGHT ? right - wide : x;
    }

    private float centered(float wide) { return left + (width - wide) / 2; }

    /** O tamanho de um ponto do desenho na última medida. */
    protected float drawnUnit() { return measuredAt; }

    protected float opacity() { return (float) look().opacity; }

    /** Onde o texto começa. */
    protected float textLeft() { return left + (PAD_X + indent()) * measuredAt; }

    protected float middle() { return top + height / 2F; }

    /** O espaço do desenho mudou sem as linhas mudarem. */
    protected void remeasure() { measuredWith = -1; }
}
