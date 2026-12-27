package com.exemplo.paivapack.hud;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.PanelLook;
import com.exemplo.paivapack.core.Size;
import com.exemplo.paivapack.core.Tint;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Arrastar os painéis, mudar o tamanho com a roda do mouse e devolver ao lugar com o botão direito. Tudo em pontos reais da tela. */
public final class HudEditor extends Screen {
    private static final float SNAP = 9;
    private static final float EDGE = 8;
    private static final float APART = 26;

    /** Solto a menos que isto de onde foi pego, foi só um clique. */
    private static final int STILL = 4;
    /** O que não é painel, no fim da fila de grupos. */
    private static final String[] MORE = {"SIZES", "MARKS"};

    private final Screen back;
    /** O painel que já abre com os ajustes; vazio para nenhum. */
    private String first;
    private final Ink ink = new Ink();
    private final Ink paper = new Ink();
    private Sheet sheet;
    /** De quem são os ajustes abertos; nulo se são os tamanhos. */
    private Panel chosen;
    private boolean sheetRight;
    private boolean dragged;
    /** @param group nulo nos que não são um grupo */
    private record Word(String id, PanelGroup group, float x, float y, float w, float h) { }

    private List<Panel> all = List.of();
    /** Os do grupo escolhido: só eles se movem. */
    private List<Panel> panels = List.of();
    private final List<Word> words = new ArrayList<>();
    private PanelGroup group;
    private Panel held;
    private int gripX;
    private int gripY;
    private int fromX;
    private int fromY;
    private boolean guideX;
    private boolean guideY;
    private float dark;

    public HudEditor(Screen back) { this(back, ""); }

    /** @param panel o que já abre com os ajustes à vista */
    public HudEditor(Screen back, String panel) {
        super(Component.literal(t("Configurar painéis", "Set up panels")));
        this.back = back;
        first = panel;
    }

    private int px(double gui) { return (int) Math.round(gui * minecraft.getWindow().getGuiScale()); }

    private int screenW() { return minecraft.getWindow().getWidth(); }

    private int screenH() { return minecraft.getWindow().getHeight(); }

    @Override
    protected void init() {
        all = Hud.enabled();
        if (group == null) {
            // Abre no grupo que está na tela agora
            Map<PanelGroup, Integer> now = new EnumMap<>(PanelGroup.class);
            for (Panel p : all) if (!p.rows().isEmpty()) now.merge(PanelGroup.of(p.id), 1, Integer::sum);
            now.remove(PanelGroup.GENERAL);
            group = now.isEmpty() ? PanelGroup.GENERAL : Collections.max(now.entrySet(), Map.Entry.comparingByValue()).getKey();
        }
        for (Panel p : all) p.showSample();
        Panel asked = all.stream().filter(p -> p.id.equals(first)).findFirst().orElse(null);
        first = "";
        choose(asked == null ? group : PanelGroup.of(asked.id));
        if (asked != null) open(asked);
    }

    private void open(Panel p) {
        Config c = PaivaPack.config();
        PanelLook look = c.look(p.id);
        chosen = p;
        sheetRight = p.left() + p.width() / 2 < screenW() / 2;
        Sheet s = sheet = new Sheet(p.name(), this::remeasure, () -> sheet = null);
        p.settings(s);
        s.head(t("Painel", "Panel"))
                .percent(t("Tamanho de tudo", "Overall size"), PanelLook.LEAST, PanelLook.MOST, () -> look.size, v -> look.size = v)
                .percent(t("Largura", "Width"), 0.5, 2, () -> look.width, v -> look.width = v)
                .percent(t("Espaço entre as linhas", "Line spacing"), 0.7, 1.6, () -> look.spacing, v -> look.spacing = v)
                .percent(t("Fundo", "Background"), 0, 0.8, () -> look.background < 0 ? c.panelBackground : look.background, v -> look.background = v)
                .toggle(t("Mesmo fundo dos outros", "Same background as the others"), () -> look.background < 0, v -> look.background = v ? PanelLook.NORMAL : c.panelBackground)
                .percent(t("Opacidade", "Opacity"), 0.2, 1, () -> look.opacity, v -> look.opacity = v)
                .color(t("Cor do fundo", "Background color"), Colors.BLACK, () -> look.backColor, v -> look.backColor = v)
                .percent(t("Cantos redondos", "Round corners"), 0, 2, () -> look.corners, v -> look.corners = v)
                .percent(t("Linha em volta", "Border line"), 0, 1, () -> look.rim, v -> look.rim = v)
                .color(t("Cor da linha em volta", "Border color"), Colors.WHITE, () -> look.rimColor, v -> look.rimColor = v)
                .percent(t("Tamanho das letras", "Text size"), 0.6, 1.8, () -> look.letters, v -> look.letters = v)
                .toggle(t("Título", "Title"), () -> look.title, v -> look.title = v)
                .percent(t("Tamanho do título", "Title size"), 0.6, 2.5, () -> look.head, v -> look.head = v)
                .choice(t("Texto", "Text"), List.of("Normal", t("Esquerda", "Left"), t("Meio", "Middle"), t("Direita", "Right")), () -> look.align, v -> look.align = v)
                .color(t("Cor do título", "Title color"), Colors.WHITE, () -> look.titleColor, v -> look.titleColor = v)
                .color(t("Cor dos nomes", "Name color"), Colors.WHITE, () -> look.nameColor, v -> look.nameColor = v)
                .color(t("Cor dos números", "Number color"), Colors.WHITE, () -> look.valueColor, v -> look.valueColor = v);
        List<String> rows = new ArrayList<>(p.named() ? p.rows().stream().map(Row::label).filter(k -> !k.isBlank()).distinct().toList() : List.of());
        for (String k : look.hidden) if (!rows.contains(k)) rows.add(k);
        if (!rows.isEmpty()) s.head(t("Linhas que aparecem", "Lines shown"));
        for (String k : rows) s.toggle(k, () -> !look.hidden.contains(k), v -> look.show(k, v));
        s.head("").button(t("Usar este visual em todos", "Use this look on all panels"), () -> {
            for (Panel other : all) {
                if (other == p) continue;
                PanelLook next = look.copy();
                next.hidden = c.look(other.id).hidden;
                c.looks.put(other.id, next);
            }
        }).button(t("Devolver ao lugar", "Put it back in place"), p::goHome).button(t("Voltar ao normal", "Reset to normal"), () -> {
            c.looks.remove(p.id);
            p.forget();
            open(p);
        });
    }

    /** Os tamanhos do que não é painel, e o que vale para todos eles. */
    private void sizes() {
        Config c = PaivaPack.config();
        chosen = null;
        sheetRight = true;
        Sheet s = sheet = new Sheet(t("Visual do mod", "Mod look"), this::remeasure, () -> sheet = null);
        s.head(t("Cores", "Colors"));
        for (Tint k : Tint.values()) s.color(k.label(), k.normal, () -> c.tints.getOrDefault(k, -1), v -> {
            if (v < 0) c.tints.remove(k);
            else c.tints.put(k, v);
        });
        s.percent(t("Sombra das letras", "Text shadow"), 0, 1, () -> c.textShadow, v -> c.textShadow = v);
        s.head(t("Painéis", "Panels"));
        size(s, Size.PANELS);
        s.percent(t("Fundo de todos", "Background of all"), 0, 0.8, () -> c.panelBackground, v -> c.panelBackground = v);
        s.head(t("Menus", "Menus"));
        for (Size k : new Size[] {Size.MENUS, Size.BOARDS, Size.ITEMS, Size.TOOLTIPS, Size.SLOTS, Size.CARDS}) size(s, k);
        s.head(t("Baús e inventário", "Chests and inventory")).percent(t("Fundo", "Background"), 0.2, 1, () -> c.chestDark, v -> c.chestDark = v);
        s.percent(t("Linhas dos espaços", "Slot lines"), 0, 1, () -> c.chestLines, v -> c.chestLines = v);
        s.color(t("Cor do fundo", "Background color"), Colors.BLACK, () -> c.chestColor, v -> c.chestColor = v);
        s.head(t("Na tela", "On screen"));
        for (Size k : new Size[] {Size.ALERTS, Size.VITALS, Size.LABELS, Size.TAB}) size(s, k);
        s.percent(t("Altura dos avisos", "Alert height"), 0.02, 0.85, () -> c.alertHeight, v -> {
            c.alertHeight = v;
            Alerts.quiet(t("Os avisos aparecem aqui", "Alerts show up here"));
        });
        s.percent(t("Tempo dos avisos", "Alert time"), 0.4, 3, () -> c.alertTime, v -> {
            c.alertTime = v;
            Alerts.quiet(t("Os avisos ficam este tempo", "Alerts stay this long"));
        });
        s.head(t("Opacidade", "Opacity")).percent(t("Escuro atrás das telas", "Dark behind the screens"), 0.3, 1, () -> c.menuDark, v -> c.menuDark = v);
        for (Size k : new Size[] {Size.BOARDS, Size.TOOLTIPS, Size.SLOTS, Size.ALERTS, Size.VITALS, Size.LABELS, Size.TAB}) {
            s.slider(k.label(), k.name() + " fade", 0.2, 1, 0.05, () -> c.fade(k), v -> c.fades.put(k, v), v -> Math.round(v * 100) + "%");
        }
        s.head("Chat").percent(t("Letras do chat", "Chat text"), 0.8, 2, () -> c.chatSize, v -> c.chatSize = v)
                .slider(t("Largura do chat", "Chat width"), Config.CHAT_WIDE[0], Config.CHAT_WIDE[1], 10, () -> c.chatWide, v -> c.chatWide = (int) v, Sheet::number)
                .slider(t("Altura do chat", "Chat height"), Config.CHAT_TALL[0], Config.CHAT_TALL[1], 10, () -> c.chatTall, v -> c.chatTall = (int) v, Sheet::number);
        s.head("").button(t("Voltar ao normal", "Reset to normal"), () -> {
            Config normal = new Config();
            c.sizes.clear();
            c.fades.clear();
            c.tints.clear();
            c.menuDark = normal.menuDark;
            c.chestDark = normal.chestDark;
            c.chestLines = normal.chestLines;
            c.chestColor = normal.chestColor;
            c.textShadow = normal.textShadow;
            c.alertTime = normal.alertTime;
            c.alertHeight = normal.alertHeight;
            c.panelBackground = normal.panelBackground;
            c.chatSize = normal.chatSize;
            c.chatWide = normal.chatWide;
            c.chatTall = normal.chatTall;
        });
    }

    private void size(Sheet s, Size of) {
        Config c = PaivaPack.config();
        s.percent(of.label(), Size.LEAST, Size.MOST, () -> c.size(of), v -> {
            c.sizes.put(of, v);
            if (of == Size.ALERTS) Alerts.quiet(t("Os avisos ficam assim", "Alerts look like this"));
        });
    }

    private void remeasure() { for (Panel p : all) p.remeasure(); }

    /** Para os testes: a folha aberta, ou nulo. */
    public Sheet sheet() { return sheet; }

    private void choose(PanelGroup next) {
        group = next;
        panels = new ArrayList<>(all.stream().filter(p -> PanelGroup.of(p.id) == next).toList());
    }

    /** Para os testes: o meio da palavra de um grupo, em pontos da tela. */
    public float[] word(String name) {
        return words.stream().filter(k -> k.id.equals(name)).findFirst().map(k -> new float[] {k.x + k.w / 2, k.y + k.h / 2}).orElse(null);
    }

    /** Para os testes: os pares de painéis do grupo em que um cobre o outro. */
    public String covered() {
        StringBuilder pairs = new StringBuilder();
        for (Panel a : panels) for (Panel b : panels) {
            if (a.id.compareTo(b.id) < 0 && a.stacked() && b.stacked() && a.left() < b.left() + b.width() && b.left() < a.left() + a.width()
                    && a.top() < b.top() + b.height() && b.top() < a.top() + a.height()) pairs.append(a.id).append('+').append(b.id).append(' ');
        }
        return pairs.toString();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) { }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        float s = Ink.scale();
        int w = screenW();
        int h = screenH();
        dark = Math.min(0.45F, dark + delta * 0.09F);
        ink.start();
        ink.rect(0, 0, w, h, Colors.argb(dark, Colors.BLACK));
        if (guideX) ink.rect(w / 2F, 0, 1, h, Colors.argb(0.6, Colors.WHITE));
        if (guideY) ink.rect(0, h / 2F, w, 1, Colors.argb(0.6, Colors.WHITE));
        List<Panel> together = all.stream().filter(p -> panels.contains(p) || PanelGroup.of(p.id) == PanelGroup.GENERAL).toList();
        if (!Hud.layout(together, w, h)) { // na tela pequena, os de outra categoria dão lugar aos que estão sendo arrumados
            together = panels;
            Hud.layout(together, w, h);
        }
        for (Panel p : together) if (!panels.contains(p)) p.draw(ink, 0.32F);
        Panel over = held != null ? held : at(px(mouseX), px(mouseY));
        for (Panel p : panels) {
            if (!p.empty()) ink.ring(p.left(), p.top(), p.width(), p.height(), 16 * s, 1, Colors.argb(p == over || sheet != null && p == chosen ? 0.9 : 0.16, Colors.WHITE));
            p.draw(ink, 1);
        }
        Type title = Style.MARK.at(s);
        Type help = Style.DETAIL.at(s);
        String name = all.isEmpty() ? t("Nenhum painel ligado", "No panel is on") : t("Configurar painéis", "Set up panels");
        String text = all.isEmpty() ? t("Ligue um painel no menu para ele aparecer aqui.", "Turn a panel on in the menu to see it here.")
                : t("Clique em um painel para ajustar tudo nele. Arraste para mover. A roda do mouse muda o tamanho.",
                "Click a panel to adjust everything in it. Drag to move. The mouse wheel changes the size.");
        words.clear();
        if (sheet == null) help(w, h * 0.64F, s, name, text, title, help, px(mouseX), px(mouseY)); // com os ajustes abertos, a tela fica livre
        ink.show(g);
        for (Panel p : panels) if (!p.empty()) p.over(g);
        if (sheet == null) return;
        paper.start();
        sheet.draw(paper, sheetRight, w, h, s, px(mouseX), px(mouseY));
        paper.show(g);
    }

    private void help(int w, float y, float s, String name, String text, Type title, Type help, int mx, int my) {
        float half = Math.max(help.width(text), wordsWidth(s)) / 2 + 28 * s;
        ink.round(w / 2F - half, y - 42 * s, half * 2, 112 * s, 18 * s, Colors.argb(0.72, Colors.BLACK));
        ink.text(title, name, (w - title.width(name)) / 2, y - 8 * s, Colors.argb(1, Colors.WHITE));
        ink.text(help, text, (w - help.width(text)) / 2, y + 16 * s, Colors.argb(0.85, Colors.WHITE));
        words(w, y + 48 * s, s, mx, my);
    }

    private void words(int w, float base, float s, int mx, int my) {
        Type type = Style.BODY.at(s);
        float gap = APART * s;
        float x = (w - wordsWidth(s)) / 2;
        for (PanelGroup k : PanelGroup.values()) {
            if (!used(k)) continue;
            Word word = new Word(k.name(), k, x - gap / 2, base - 22 * s, type.width(k.label()) + gap, 32 * s);
            words.add(word);
            ink.shaded(type, k.label(), x, base, Colors.argb(1, k == group || on(word, mx, my) ? Colors.WHITE : 0xA8A8A8));
            if (k == group) ink.rect(x, base + 7 * s, type.width(k.label()), Math.max(1, Math.round(s)), Colors.argb(1, Colors.WHITE));
            x += type.width(k.label()) + gap;
        }
        ink.rect(x - gap / 2, base - 13 * s, Math.max(1, Math.round(s)), 17 * s, Colors.argb(0.4, Colors.WHITE));
        for (String id : MORE) {
            Word word = new Word(id, null, x - gap / 2, base - 22 * s, type.width(more(id)) + gap, 32 * s);
            words.add(word);
            ink.shaded(type, more(id), x, base, Colors.argb(1, on(word, mx, my) ? Colors.WHITE : 0xA8A8A8));
            x += word.w;
        }
    }

    private static String more(String id) { return id.equals("SIZES") ? t("Visual do mod", "Mod look") : t("Marcas do mundo", "World marks"); }

    private float wordsWidth(float s) {
        float wide = -APART * s;
        for (String id : MORE) wide += Style.BODY.at(s).width(more(id)) + APART * s;
        for (PanelGroup k : PanelGroup.values()) if (used(k)) wide += Style.BODY.at(s).width(k.label()) + APART * s;
        return wide;
    }

    private boolean used(PanelGroup k) { return all.stream().anyMatch(p -> PanelGroup.of(p.id) == k); }

    private static boolean on(Word k, int x, int y) { return x >= k.x && x < k.x + k.w && y >= k.y && y < k.y + k.h; }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (sheet != null && sheet.covers(px(event.x()))) {
            if (event.button() == 0) sheet.press(px(event.x()), px(event.y()));
            return true;
        }
        for (Word k : words) {
            if (event.button() != 0 || !on(k, px(event.x()), px(event.y()))) continue;
            if (k.id.equals("MARKS")) minecraft.gui.setScreen(new MarksScreen(this));
            else if (k.group == null) sizes();
            else choose(k.group);
            return true;
        }
        Panel p = at(px(event.x()), px(event.y()));
        if (p == null) {
            sheet = null;
            return false;
        }
        dragged = false;
        if (event.button() == 1) {
            p.goHome();
        } else if (event.button() == 0) {
            held = p;
            panels.remove(p); // o que foi pego fica por cima dos outros
            panels.add(p);
            gripX = px(event.x()) - p.left();
            gripY = px(event.y()) - p.top();
            fromX = px(event.x());
            fromY = px(event.y());
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (sheet != null && sheet.drag(px(event.x()))) return true;
        if (held == null) return false;
        if (!dragged && Math.hypot(px(event.x()) - fromX, px(event.y()) - fromY) < STILL) return true;
        dragged = true;
        int w = held.width();
        int h = held.height();
        int x = px(event.x()) - gripX;
        int y = px(event.y()) - gripY;
        float snap = SNAP * Ink.scale();
        guideX = Math.abs(x + w / 2 - screenW() / 2) <= snap;
        guideY = Math.abs(y + h / 2 - screenH() / 2) <= snap;
        x = guideX ? (screenW() - w) / 2 : edge(x, w, screenW());
        y = guideY ? (screenH() - h) / 2 : edge(y, h, screenH());
        held.grab(screenW(), screenH()).move(x, y, screenW(), w, screenH(), h);
        return true;
    }

    /** Perto da borda, deixa uma margem igual para todos. */
    private static int edge(int at, int size, int screen) {
        float snap = SNAP * Ink.scale();
        int edge = Math.round(EDGE * Ink.scale());
        if (Math.abs(at - edge) <= snap) return edge;
        return Math.abs(at + size - (screen - edge)) <= snap ? screen - edge - size : at;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (sheet != null) sheet.release();
        if (held != null && !dragged) open(held);
        held = null;
        guideX = guideY = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (scrollY == 0) return false;
        if (sheet != null && sheet.covers(px(x))) {
            sheet.scroll(scrollY);
            return true;
        }
        Panel p = at(px(x), px(y));
        if (p == null) return false;
        PaivaPack.config().look(p.id).zoom(scrollY > 0 ? 1 : -1);
        remeasure();
        return true;
    }

    private Panel at(int x, int y) {
        for (Panel p : panels.reversed()) {
            if (!p.empty() && x >= p.left() && x < p.left() + p.width() && y >= p.top() && y < p.top() + p.height()) return p;
        }
        return null;
    }

    @Override
    public void removed() {
        PaivaPack.config().looks.values().removeIf(PanelLook::plain);
        remeasure();
        PaivaPack.config().save();
        Hud.touch();
    }

    @Override
    public void onClose() {
        if (sheet != null) sheet = null; // primeiro fecha os ajustes
        else minecraft.gui.setScreen(back);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
