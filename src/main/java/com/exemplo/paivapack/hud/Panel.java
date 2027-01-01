package com.exemplo.paivapack.hud;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.PanelLook;
import com.exemplo.paivapack.core.Place;
import com.exemplo.paivapack.core.Size;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.inventory.Icons;
import com.exemplo.paivapack.paint.Atlas;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Kit;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.hud.PanelOwners.Mark;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.Items;
import org.slf4j.LoggerFactory;

/** Um grupo de informação na tela: título na moldura da cor do assunto e uma linha para cada coisa, com o item dela. É refeito quando algo muda, nunca a cada quadro. As medidas são em pontos reais da tela. */
public class Panel {
    /** As medidas de um visual. @param base do alto do painel até a linha de baixo do título */
    private record Form(float padX, float padTop, float padBottom, float title, float base, float line, float big, float bar, float least) { }

    /** Só o texto, solto sobre o jogo. */
    private static final Form PLAIN = new Form(16, 11, 11, 23, 24, 23, 45, 9, 216);
    /** Com a moldura: o título fica na linha de cima, e a barra é a própria linha. */
    private static final Form FRAMED = new Form(11, 10, 8, 10, 13, 21, 31, 0, 176);
    /** Do alto do painel até a linha de cima da moldura. */
    private static final float FRAME = 8;
    private static final float GAP = 24;
    static final float RADIUS = 7;
    /** O item antes de uma linha, e quanto ela anda para dar lugar a ele. */
    private static final float ICON = 16;
    private static final float ICON_ROOM = 21;
    /** Uma pedra colorida, e o espaço entre as contas de uma linha. */
    private static final float GEM = 12;
    private static final float APART = 10;
    /** Toda pilha tem pelo menos uma largura mínima, e ela cresce aos saltos: um número que muda não faz o painel tremer. */
    private static final float STEP = 24;
    /** Um texto maior que isto não alarga os vizinhos. */
    private static final float MOST = 384;

    private static final int LABELS = 0xFFD9D5E3;
    private static final int MONEY = 0xFFD27A;
    private static final int TRACK = 0x8C000000;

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
    /** O que está à vista é de verdade, e não o exemplo do editor. */
    private boolean real;
    /** As que o jogador não escondeu. */
    private List<Row> kept = List.of();
    private String title = "";
    private int tinted = -1;
    private int natural;
    private int width;
    private int height;
    private int left;
    private int top;
    /** Os itens do último desenho. */
    private List<Mark> marks = List.of();
    /** O de cada linha à vista, na mesma ordem; nulo se ela não tem. */
    private RowIcons.Look[] looks = {};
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

    /** O que vai na moldura. */
    protected String heading() { return Words.t(portuguese, english); }

    /** A cor do título agora, ou -1 para a do assunto. */
    protected int accent() { return -1; }

    /** A moldura também segue {@link #accent}. */
    protected boolean rimmed() { return false; }

    /** Se as linhas podem levar o item delas. */
    protected boolean pictured() { return true; }

    /** O título fica no meio, mesmo com as linhas à esquerda. */
    protected boolean crowned() { return false; }

    /** Tem um lugar só dele, no meio do lado direito, e a pilha desvia. */
    protected boolean rests() { return false; }

    /** Está nesse lugar agora: o jogador não o moveu. */
    final boolean resting() { return rests() && place() == null && !rows.isEmpty(); }

    final void rest(int screenW, int screenH, int edge) {
        measure();
        width = natural;
        left = Math.max(0, screenW - edge - width);
        // A conta do jogo: dois terços acima do meio da tela
        top = Math.clamp(Math.round(screenH / 2F - height * 2 / 3F), 0, Math.max(0, screenH - height));
    }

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

    /** O que a busca lê: os dois idiomas e o grupo. */
    String names() { return portuguese + " " + english + " " + PanelGroup.of(id).label(); }

    /** Nada para desenhar agora. */
    boolean empty() { return rows.isEmpty() || kept.isEmpty() && extra() <= 0; }

    private static int faults;

    /** Para os testes: quantas vezes um painel deu erro. */
    public static int broken() { return faults; }

    /** Verdadeiro se o painel mudou e a tela precisa ser remontada. */
    boolean update() {
        List<Row> now;
        try {
            now = live.get();
        } catch (RuntimeException e) {
            // Um painel com defeito some; o jogo continua
            if (faults++ < 5) LoggerFactory.getLogger("PaivaPack").error("O painel {} deu erro", id, e);
            now = List.of();
        }
        real = !now.isEmpty();
        return set(now) | moved();
    }

    /** Tem dados do jogo agora. */
    boolean live() { return real; }

    java.util.Set<String> sampled() { return sample.get().stream().map(Row::label).collect(java.util.stream.Collectors.toSet()); }

    void showSample() {
        if (rows.isEmpty() && set(sample.get())) moved();
    }

    private boolean set(List<Row> next) {
        String name = heading();
        int tint = accent();
        if (next.equals(rows) && name.equals(title) && tint == tinted) return false;
        rows = next;
        title = name;
        tinted = tint;
        measuredWith = -1;
        return true;
    }

    public List<Row> rows() { return rows; }

    String title() { return title; }

    /** Nulo enquanto o jogador não o move. */
    private Place place() { return PaivaPack.config().panels.get(id); }

    /** O tamanho dos painéis empilhados: menor que 1 só quando não cabem todos na tela. */
    static void fit(float size) { fit = size; }

    /** Menor que 1 só enquanto a prévia dele é desenhada. */
    private float shrink = 1;
    /** Os itens da última prévia. */
    List<Mark> pictured = List.of();

    private float unit() { return Ink.scale(Size.PANELS) * (float) look().size * (place() == null && !rests() ? fit : 1) * shrink; }

    /** Desenha o painel em outro lugar, do jeito que ele fica no jogo, sem mexer em onde ele está. @return a altura; zero se não há o que mostrar */
    int picture(Ink ink, int x, int y, int room, int most) {
        List<Mark> own = marks;
        pictured = List.of();
        showSample();
        int wasLeft = left, wasTop = top, wasWidth = width;
        measure();
        if (empty()) return 0;
        shrink = Math.min(1, Math.min(room / (float) natural, most / (float) height));
        measure();
        width = natural;
        left = x + (room - width) / 2;
        top = y;
        int tall = height;
        draw(ink, 1);
        pictured = marks;
        marks = own;
        shrink = 1;
        measure();
        left = wasLeft;
        top = wasTop;
        width = wasWidth;
        return tall;
    }

    private Form form() {
        Form f = Kit.themed() ? FRAMED : PLAIN;
        float p = (float) look().pad;
        return p == 1 ? f : new Form(f.padX * p, f.padTop + 6 * (p - 1), f.padBottom * p, f.title, f.base, f.line, f.big, f.bar, f.least);
    }

    private static Type head(float at) { return (Kit.themed() ? Style.HEAD : Style.LABEL).at(at); }

    private static Type sum(float at) { return (Kit.themed() ? Style.SUM : Style.HERO).at(at); }

    /** As linhas levam itens: não em quem já tem um desenho próprio, nem em um painel quase apagado, porque o item não apaga junto. */
    private boolean pictures() { return pictured() && Kit.themed() && PaivaPack.config().panelIcons && look().icons && indent() == 0 && look().opacity > 0.6; }

    /** Uma frase ou um número grande só leva item quando fala dele; o resto sempre leva, para os nomes ficarem alinhados. */
    private RowIcons.Look iconOf(Row r) {
        if (r.label().isBlank() || r.mark() != Row.NONE) return null;
        RowIcons.Look look = RowIcons.of(id, r);
        return look.own() && (look.color() >= 0 || look.icon().is(Items.PLAYER_HEAD)) || !r.big() && !r.value().isEmpty() ? look : null;
    }

    List<Mark> marks() { return marks; }

    /** Os itens vão por cima do que já está pronto. */
    final void icons(GuiGraphicsExtractor g, float gui) { icons(g, gui, null); }

    /** @param over esquerda, topo, largura e altura do que está por cima do painel, ou nulo: os itens seriam desenhados sobre ele */
    final void icons(GuiGraphicsExtractor g, float gui, float[] over) {
        for (Mark m : marks) {
            boolean under = over != null && m.x() < over[0] + over[2] && m.x() + m.size() > over[0] && m.y() < over[1] + over[3] && m.y() + m.size() > over[1];
            if (!under) Kit.item(g, m.stack(), m.x(), m.y(), m.size(), gui);
        }
    }

    private void measure() {
        float u = unit();
        if (u == measuredAt && measuredWith == Atlas.generation()) return;
        measuredAt = u;
        measuredWith = Atlas.generation();
        PanelLook look = look();
        kept = look.sorted(rows.stream().filter(r -> !skips(r)).map(r -> look.brief ? r.brief() : r).toList(), Row::label);
        Form form = form();
        boolean pictures = pictures();
        looks = new RowIcons.Look[kept.size()];
        float l = u * (float) look.letters;
        float grow = (float) look.letters;
        float w = Math.max(look.title ? head(u * (float) look.head).width(title) + (Kit.themed() ? 12 * u : 0) : 0, extra() * u);
        float h = form.padTop + form.padBottom + extra();
        float line = (float) look.spacing;
        if (look.title) h += form.title * line * (float) look.head;
        Type label = Style.BODY.at(l);
        Type value = Style.VALUE.at(l);
        for (int i = 0; i < looks.length; i++) {
            Row r = kept.get(i);
            looks[i] = pictures ? iconOf(r) : null;
            float room = (looks[i] == null && r.mark() == Row.NONE ? 0 : ICON_ROOM * l) + (r.bar() >= 0 && Kit.themed() ? 12 * l : 0);
            w = Math.max(w, room + (r.big() ? sum(l).width(r.value()) + 9 * u + label.width(r.label())
                    : label.width(r.label()) + (!r.bits().isEmpty() ? (r.label().isEmpty() ? 0 : GAP * u) + bits(r, value, l) : r.value().isEmpty() ? 0 : GAP * u + value.width(r.value()))));
            h += r.big() ? form.big * line * grow : form.line * part(r) * line * grow + (r.bar() < 0 ? 0 : form.bar);
        }
        float needs = w / u + indent() + form.padX * 2;
        // Mais estreito só até onde as linhas cabem
        float wide = (float) (Math.ceil(Math.max(form.least, needs) / STEP) * STEP * look.width);
        natural = Math.round(Math.max(needs, wide) * u);
        width = natural;
        height = Math.round(h * u);
    }

    /** Uma linha vazia é só um respiro. */
    private static float part(Row r) { return r.label().isEmpty() && r.value().isEmpty() && r.bits().isEmpty() ? 0.45F : 1; }

    private static float bit(Row.Bit b, Type value, float l) { return (!b.icon().isEmpty() ? ICON + 4 : b.text().isEmpty() ? GEM : 0) * l + (b.text().isEmpty() ? 0 : value.width(b.text())); }

    /** Textos lado a lado, sem item no meio, pedem mais ar. */
    private static float apart(Row r) { return r.bits().stream().anyMatch(b -> b.icon().isEmpty() && !b.text().isEmpty()) ? 2 * APART : APART; }

    private static float bits(Row r, Type value, float l) {
        float w = (r.bits().size() - 1) * apart(r) * l;
        for (Row.Bit b : r.bits()) w += bit(b, value, l);
        return w;
    }

    /** A largura que ele pede à pilha; zero se está fora dela, vazio se é largo demais para os outros o seguirem, ou se foi o jogador que o alargou. */
    int asks() {
        if (rows.isEmpty() || place() != null || rests()) return 0;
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
            p.move(left, top, screenW, width, screenH, height, Ink.scale());
            return p;
        });
    }

    void goHome() { PaivaPack.config().panels.remove(id); }

    boolean locked() { return PaivaPack.config().lockedPanels.contains(id); }

    /** Põe o painel neste ponto da tela e guarda. O lado em que ele está preso continua o mesmo. */
    void moveTo(int x, int y, int screenW, int screenH) {
        Place p = loosen(screenW, screenH);
        left = Math.clamp(x, 0, Math.max(0, screenW - width));
        top = Math.clamp(y, 0, Math.max(0, screenH - height));
        p.move(left, top, screenW, width, screenH, height, Ink.scale());
    }

    /** Solta da pilha já com o tamanho que ele tem fora dela: lá, a largura era a dos vizinhos. */
    Place loosen(int screenW, int screenH) {
        Place p = grab(screenW, screenH);
        measure();
        width = natural;
        return p;
    }

    /** Prende a outro lado sem sair do lugar. */
    void hold(int across, int down, int screenW, int screenH) {
        Place p = loosen(screenW, screenH);
        p.across = across;
        p.down = down;
        p.move(left, top, screenW, width, screenH, height, Ink.scale());
    }

    /** A que lado está preso; solto se ainda está na pilha. */
    int across() { return place() == null ? Place.FREE : place().across; }

    int down() { return place() == null ? Place.FREE : place().down; }

    /** @param shared a largura de todos os painéis desta pilha, para os títulos e os números ficarem na mesma linha */
    void settle(Stack stack, int shared, int screenW, int screenH) {
        if (rows.isEmpty()) return;
        measure();
        if (empty()) return;
        Place p = place();
        // Quem escolheu a largura ou o tamanho deste não quer que os vizinhos mandem nele; e um mapa alargado só cobriria mais a tela
        width = p != null || extra() > 0 || look().width != 1 || look().size != 1 ? natural : Math.max(natural, shared);
        if (p != null) {
            left = p.left(screenW, width, Ink.scale());
            top = p.top(screenH, height, Ink.scale());
        } else {
            stack.add(width, height);
            left = stack.left();
            top = stack.top();
        }
    }

    /** Só para mostrar: vale até a próxima vez que a tela for montada. */
    void put(int x, int y) {
        left = x;
        top = y;
    }

    boolean placed() { return place() != null; }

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
        ink.shade(look.shade < 0 ? PaivaPack.config().textShadow : look.shade);
        double background = look.background < 0 ? PaivaPack.config().panelBack() : look.background;
        Form form = form();
        float x = left + (form.padX + indent()) * u;
        float right = left + width - form.padX * u;
        // No meio do alto da tela, o texto também fica no meio
        int align = look.align != PanelLook.AUTO ? look.align : side == Stack.Side.TOP && place() == null ? PanelLook.MIDDLE : PanelLook.LEFT;
        int subject = PanelGroup.color(id), theme = tinted >= 0 ? tinted : subject;
        boolean framed = Kit.themed();
        float big = u * (float) look.head;
        float name = look.title ? head(big).width(title) : 0;
        float from = begin(crowned() && look.align == PanelLook.AUTO ? PanelLook.MIDDLE : align, x + (framed ? 4 * u : 0), right - (framed ? 4 * u : 0), name);
        float radius = (framed ? RADIUS : 16) * (float) look.corners * u;
        if (background > 0) ink.round(left, top, width, height, radius, Colors.argb(background, look.backColor >= 0 ? look.backColor : Kit.back()));
        if (framed || look.rim > 0) {
            float down = framed && look.title ? FRAME * big : 0;
            int rim = look.rimColor >= 0 ? look.rimColor : !framed ? Colors.WHITE : rimmed() ? theme : subject;
            ink.ring(left, top + down, width, height - down, radius, Math.max(1, Math.round(u * (float) look.thick)), Colors.argb(look.rim > 0 ? look.rim : 0.6, rim), down > 0 ? from - 5 * u : 0, down > 0 ? from + name + 5 * u : 0);
        }
        float y = top + form.padTop * u;
        float line = (float) look.spacing;
        int names = look.nameColor >= 0 ? Colors.argb(1, look.nameColor) : framed ? LABELS : Colors.argb(0.88, Colors.WHITE);
        float l = u * (float) look.letters;
        if (look.title) {
            int color = look.titleColor >= 0 ? Colors.argb(1, look.titleColor) : framed ? Colors.argb(1, theme) : Colors.argb(0.82, Colors.WHITE);
            ink.shaded(head(big), title, from, top + form.base * big, color);
            y += form.title * line * big;
        }
        Type label = Style.BODY.at(l);
        Type value = Style.VALUE.at(l);
        marks = new ArrayList<>(looks.length);
        for (int i = 0; i < looks.length; i++) {
            Row r = kept.get(i);
            RowIcons.Look icon = looks[i];
            float room = icon == null && r.mark() == Row.NONE ? 0 : ICON_ROOM * l;
            // As cores que avisam algo, como o verde e o vermelho, continuam
            boolean plain = r.color() == Colors.WHITE;
            int color = Colors.argb(1, !plain ? r.color() : look.valueColor >= 0 ? look.valueColor : framed && pictured() && RowIcons.money(id, r) ? MONEY : Colors.WHITE);
            int called = r.name() >= 0 && look.nameColor < 0 ? Colors.argb(1, r.name()) : icon != null && icon.color() >= 0 && look.nameColor < 0 ? Colors.argb(1, icon.color()) : names;
            float tall = (r.big() ? form.big : form.line * part(r)) * line * l;
            boolean alone = r.value().isEmpty() && r.bits().isEmpty();
            float start = r.big() ? begin(align, x, right, room + sum(l).width(r.value()) + 9 * u + label.width(r.label()))
                    : alone ? begin(align, x, right, room + label.width(r.label())) : x;
            if (icon != null) marks.add(new Mark(icon.icon(), start, y + (tall - ICON * l) / 2, ICON * l));
            if (r.mark() != Row.NONE) sign(ink, r.mark(), start, y + tall / 2, l);
            start += room;
            if (r.big()) {
                float base = y + (framed ? tall / 2 + 8 * l : 32 * l);
                float end = ink.shaded(sum(l), r.value(), start, base, plain && framed && look.valueColor < 0 ? Colors.argb(1, theme) : color);
                ink.shaded(label, r.label(), end + 9 * u, base, called);
                y += tall;
                continue;
            }
            float base = y + (framed ? tall / 2 + 5.5F * l : 16 * l), edge = right;
            if (r.bar() >= 0) {
                float part = (float) Math.clamp(r.bar(), 0, 1);
                if (framed) {
                    float thick = Math.round(tall - 3 * u), at = Math.round(y + (tall - thick) / 2), wide = right - start;
                    ink.round(start, at, wide, thick, 3 * u, TRACK);
                    if (part > 0) ink.round(start, at, Math.max(6 * u, wide * part), thick, 3 * u, Colors.argb(0.5, plain ? theme : r.color()));
                    start += 6 * l;
                    edge -= 6 * l;
                } else {
                    int thick = Math.max(2, Math.round(2 * u)), at = Math.round(y + tall);
                    ink.rect(x, at + 1, right - x, thick, Colors.argb(0.35, Colors.BLACK));
                    ink.rect(x, at, right - x, thick, Colors.argb(0.28, Colors.WHITE));
                    ink.rect(x, at, (right - x) * part, thick, color);
                    y += form.bar * u;
                }
            }
            ink.shaded(label, r.label(), start, base, alone && called == names ? color : r.bar() >= 0 && framed && called == names ? 0xFFFFFFFF : called);
            if (!r.bits().isEmpty()) {
                float at = r.label().isEmpty() ? start : edge - bits(r, value, l);
                for (Row.Bit b : r.bits()) {
                    if (b.icon().isEmpty() && b.text().isEmpty()) ink.round(at, y + (tall - GEM * l) / 2, GEM * l, GEM * l, GEM * l / 2, Colors.argb(1, b.color()));
                    else if (!b.icon().isEmpty()) marks.add(new Mark(Icons.get(b.icon()), at, y + (tall - ICON * l) / 2, ICON * l));
                    if (!b.text().isEmpty()) ink.shaded(value, b.text(), at + (b.icon().isEmpty() ? 0 : ICON + 4) * l, base, Colors.argb(1, b.color()));
                    at += bit(b, value, l) + apart(r) * l;
                }
            } else if (!alone) ink.shaded(value, r.value(), edge - value.width(r.value()), base, r.bar() >= 0 && framed && !plain ? 0xFFFFFFFF : color);
            y += tall;
        }
        if (extra() > 0) {
            float wide = Math.min(right - x, extra() * u);
            drawExtra(ink, look.align == PanelLook.AUTO ? centered(wide) : begin(align, x, right, wide), y, u);
        }
        ink.shade(-1);
        ink.fade(1);
    }

    /** O certo, o xis ou a interrogação que tomam o lugar do item. */
    private static void sign(Ink ink, int mark, float x, float middle, float l) {
        int thick = Math.max(2, Math.round(2 * l));
        float c = x + ICON * l / 2, r = 4.5F * l;
        switch (mark) {
            case Row.DONE -> {
                ink.line(c - r, middle, c - r * 0.25F, middle + r * 0.75F, thick, Colors.argb(1, Colors.READY));
                ink.line(c - r * 0.25F, middle + r * 0.75F, c + r, middle - r * 0.8F, thick, Colors.argb(1, Colors.READY));
            }
            case Row.LEFT -> {
                ink.line(c - r * 0.8F, middle - r * 0.8F, c + r * 0.8F, middle + r * 0.8F, thick, Colors.argb(1, Colors.DANGER));
                ink.line(c - r * 0.8F, middle + r * 0.8F, c + r * 0.8F, middle - r * 0.8F, thick, Colors.argb(1, Colors.DANGER));
            }
            default -> {
                Type type = Style.VALUE.at(l);
                ink.shaded(type, "?", c - type.width("?") / 2, middle + 5.5F * l, Colors.argb(1, Colors.DIM));
            }
        }
    }

    private float begin(int align, float x, float right, float wide) {
        return align == PanelLook.MIDDLE ? centered(wide) : align == PanelLook.RIGHT ? right - wide : x;
    }

    private float centered(float wide) { return left + (width - wide) / 2; }

    /** O tamanho de um ponto do desenho na última medida. */
    protected float drawnUnit() { return measuredAt; }

    protected float opacity() { return (float) look().opacity; }

    /** Onde o texto começa. */
    protected float textLeft() { return left + (form().padX + indent()) * measuredAt; }

    protected float middle() { return top + height / 2F; }

    /** O espaço do desenho mudou sem as linhas mudarem. */
    protected void remeasure() { measuredWith = -1; }
}
