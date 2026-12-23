package com.exemplo.paivapack.hud;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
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

    private final Screen back;
    private final Ink ink = new Ink();
    private record Word(PanelGroup group, float x, float y, float w, float h) { }

    private List<Panel> all = List.of();
    /** Os do grupo escolhido: só eles se movem. */
    private List<Panel> panels = List.of();
    private final List<Word> words = new ArrayList<>();
    private PanelGroup group;
    private Panel held;
    private int gripX;
    private int gripY;
    private boolean guideX;
    private boolean guideY;
    private float dark;

    public HudEditor(Screen back) {
        super(Component.literal(t("Mover painéis", "Move panels")));
        this.back = back;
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
        choose(group);
    }

    private void choose(PanelGroup next) {
        group = next;
        panels = all.stream().filter(p -> PanelGroup.of(p.id) == next).toList();
    }

    /** Para os testes: o meio da palavra de um grupo, em pontos da tela. */
    public float[] word(String name) {
        return words.stream().filter(k -> k.group.name().equals(name)).findFirst().map(k -> new float[] {k.x + k.w / 2, k.y + k.h / 2}).orElse(null);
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
        Hud.layout(together, w, h);
        ink.fade(0.32F);
        for (Panel p : together) if (!panels.contains(p)) p.draw(ink, PaivaPack.config().panelBackground);
        ink.fade(1);
        Panel over = held != null ? held : at(px(mouseX), px(mouseY));
        for (Panel p : panels) {
            ink.ring(p.left(), p.top(), p.width(), p.height(), 16 * s, 1, Colors.argb(p == over ? 0.9 : 0.16, Colors.WHITE));
            p.draw(ink, PaivaPack.config().panelBackground);
        }
        Type title = Style.MARK.at(s);
        Type help = Style.DETAIL.at(s);
        String name = all.isEmpty() ? t("Nenhum painel ligado", "No panel is on") : t("Mover painéis", "Move panels");
        String text = all.isEmpty() ? t("Ligue um painel no menu para ele aparecer aqui.", "Turn a panel on in the menu to see it here.")
                : t("Arraste para mover. A roda do mouse muda o tamanho. O botão direito devolve ao lugar.",
                "Drag to move. The mouse wheel changes the size. Right click puts it back.");
        float y = h * 0.64F;
        float half = Math.max(help.width(text), wordsWidth(s)) / 2 + 28 * s;
        ink.round(w / 2F - half, y - 42 * s, half * 2, 112 * s, 18 * s, Colors.argb(0.72, Colors.BLACK));
        ink.text(title, name, (w - title.width(name)) / 2, y - 8 * s, Colors.argb(1, Colors.WHITE));
        ink.text(help, text, (w - help.width(text)) / 2, y + 16 * s, Colors.argb(0.85, Colors.WHITE));
        words(w, y + 48 * s, s, px(mouseX), px(mouseY));
        ink.show(g);
    }

    private void words(int w, float base, float s, int mx, int my) {
        words.clear();
        Type type = Style.BODY.at(s);
        float gap = APART * s;
        float x = (w - wordsWidth(s)) / 2;
        for (PanelGroup k : PanelGroup.values()) {
            if (!used(k)) continue;
            Word word = new Word(k, x - gap / 2, base - 22 * s, type.width(k.label()) + gap, 32 * s);
            words.add(word);
            ink.shaded(type, k.label(), x, base, Colors.argb(1, k == group || on(word, mx, my) ? Colors.WHITE : 0xA8A8A8));
            if (k == group) ink.rect(x, base + 7 * s, type.width(k.label()), Math.max(1, Math.round(s)), Colors.argb(1, Colors.WHITE));
            x += type.width(k.label()) + gap;
        }
    }

    private float wordsWidth(float s) {
        float wide = -APART * s;
        for (PanelGroup k : PanelGroup.values()) if (used(k)) wide += Style.BODY.at(s).width(k.label()) + APART * s;
        return wide;
    }

    private boolean used(PanelGroup k) { return all.stream().anyMatch(p -> PanelGroup.of(p.id) == k); }

    private static boolean on(Word k, int x, int y) { return x >= k.x && x < k.x + k.w && y >= k.y && y < k.y + k.h; }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        for (Word k : words) {
            if (event.button() != 0 || !on(k, px(event.x()), px(event.y()))) continue;
            choose(k.group);
            return true;
        }
        Panel p = at(px(event.x()), px(event.y()));
        if (p == null) return false;
        if (event.button() == 1) {
            p.goHome();
        } else if (event.button() == 0) {
            held = p;
            gripX = px(event.x()) - p.left();
            gripY = px(event.y()) - p.top();
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (held == null) return false;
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
        held = null;
        guideX = guideY = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        Panel p = at(px(x), px(y));
        if (p == null || scrollY == 0) return false;
        p.grab(screenW(), screenH()).zoom(scrollY > 0 ? 1 : -1);
        return true;
    }

    private Panel at(int x, int y) {
        for (Panel p : panels.reversed()) {
            if (x >= p.left() && x < p.left() + p.width() && y >= p.top() && y < p.top() + p.height()) return p;
        }
        return null;
    }

    @Override
    public void removed() {
        PaivaPack.config().save();
        Hud.touch();
    }

    @Override
    public void onClose() { minecraft.gui.setScreen(back); }

    @Override
    public boolean isPauseScreen() { return false; }
}
