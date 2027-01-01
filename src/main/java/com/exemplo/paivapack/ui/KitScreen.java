package com.exemplo.paivapack.ui;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Ease;
import com.exemplo.paivapack.core.Input;
import com.exemplo.paivapack.core.Size;
import com.exemplo.paivapack.hud.Curtain;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Kit;
import com.exemplo.paivapack.paint.Kit.Glyph;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/**
 * A base das telas no visual do kit. O que é desenhado diz na hora o que pode ser clicado, então uma lista de mil linhas custa só as que estão à vista.
 * As medidas são em unidades do desenho: 2 pontos em uma tela de 1080 linhas. Comportamento e medidas do sb-ui-kit (MIT, SB Mod Menu).
 */
abstract class KitScreen extends Screen implements Curtain {
    /** As áreas, na ordem em que o Tab passa por elas. */
    enum Zone { SEARCH, LIST, DETAIL, RAIL, TOP }

    /** @param step o que as setas para os lados fazem, ou nulo; @param drag segue o mouse enquanto o botão está apertado */
    private record Hit(String id, float x, float y, float w, float h, float[] clip, Zone zone, boolean drag, Runnable act, IntConsumer step) {
        boolean has(float px, float py) {
            return px >= x && px < x + w && py >= y && py < y + h && (clip == null || px >= clip[0] && px < clip[2] && py >= clip[1] && py < clip[3]);
        }

        boolean seen() { return clip == null || x + w > clip[0] && x < clip[2] && y + h > clip[1] && y < clip[3]; }
    }

    private record Thing(ItemStack stack, float cx, float cy, float size, float[] clip) { }

    private record Picture(Identifier of, int x, int y, int size) { }

    /** Um campo recebendo as letras. */
    protected record Edit(String id, Input input, Consumer<String> change) { }

    interface Content { float draw(float top); }

    protected static final class Scroller {
        private float target, shown, max, x, y, w, h;

        void jump(float to) { target = shown = to; }

        /** Já está no fim, ou quase. */
        boolean low() { return target >= max - 20; }

        private void by(float delta) { target = Math.clamp(target + delta, 0, max); }

        /** Rola só o bastante para o trecho ficar livre das beiradas. */
        void reveal(float top, float bottom, float height) {
            if (top - FADE < target) target = Math.max(0, top - FADE);
            else if (bottom + FADE > target + height) target = bottom + FADE - height;
        }

        void room(float content) { max = Math.max(max, content); }

        private boolean has(float px, float py) { return px >= x && px < x + w && py >= y && py < y + h; }
    }

    protected enum Tone { PRIMARY, QUIET, LINK }

    private static final float FADE = 14;
    /** Uma volta da roda do mouse passa duas linhas da lista. */
    private static final float WHEEL = 62;
    private static final long TOAST = 2600;

    private final Kit back = new Kit();
    private final Kit front = new Kit();
    /** Onde o próximo traço cai: na tela ou no que está por cima dela. */
    protected Kit k = back;
    protected final Screen parent;
    private final List<Hit> hits = new ArrayList<>();
    private final List<Thing> things = new ArrayList<>();
    private final List<Picture> pictures = new ArrayList<>();
    private final List<Scroller> scrolls = new ArrayList<>();
    private final Map<String, Float> eases = new HashMap<>();
    private float[] clip;
    protected float w;
    protected float h;
    protected float mx;
    protected float my;
    private float seconds;
    private long lastFrame = System.nanoTime();
    /** O que recebe o teclado. */
    protected String focus = "search";
    /** Só quem está no teclado vê o contorno do foco. */
    protected boolean keyboard;
    protected Edit edit;
    private String dragging;
    private boolean revealFocus;
    private String message = "";
    private long messageAt;

    KitScreen(String title, Screen parent) {
        super(Component.literal(title));
        this.parent = parent;
    }

    /** O desenho da tela, com {@link #w} por {@link #h} unidades. */
    protected abstract void paint();

    // ---- quadro

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) { }

    /** Quantos pontos da tela vale uma unidade. O menu é o mesmo em qualquer escala do jogo, e cabe sempre. */
    private float unit(int width, int height) {
        float fits = Math.max(1.5F, (float) Math.floor(Math.min(height / 500F, width / 760F) * 2) / 2);
        float wanted = fits * (float) PaivaPack.config().size(Size.MENUS);
        return Math.max(Math.min(fits, 1.5F), Math.min(wanted, Math.min(width / 565F, height / 315F)));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        seconds = Math.min(0.1F, (now - lastFrame) / 1e9F);
        lastFrame = now;
        var window = minecraft.getWindow();
        float unit = unit(window.getWidth(), window.getHeight());
        w = window.getWidth() / unit;
        h = window.getHeight() / unit;
        mx = (float) (minecraft.mouseHandler.xpos() * window.getWidth() / window.getScreenWidth()) / unit;
        my = (float) (minecraft.mouseHandler.ypos() * window.getHeight() / window.getScreenHeight()) / unit;
        hits.clear();
        things.clear();
        pictures.clear();
        scrolls.clear();
        clip = null;
        back.start(unit);
        front.start(unit);
        k = back;
        paint();
        back.ink.show(g);
        for (Thing t : things) item(g, t, unit / window.getGuiScale());
        for (Picture p : pictures) {
            g.pose().pushMatrix();
            g.pose().scale(1F / window.getGuiScale());
            g.blit(RenderPipelines.GUI_TEXTURED, p.of, p.x, p.y, 0, 0, p.size, p.size, p.size, p.size);
            g.pose().popMatrix();
        }
        if (front.ink.isEmpty()) return;
        g.nextStratum();
        front.ink.show(g);
    }

    private void item(GuiGraphicsExtractor g, Thing t, float gui) {
        float left = (t.cx - t.size / 2) * gui, top = (t.cy - t.size / 2) * gui, size = t.size * gui;
        if (t.clip != null) {
            if (top + size <= t.clip[1] * gui || top >= t.clip[3] * gui) return;
            g.enableScissor(Math.round(t.clip[0] * gui), Math.round(t.clip[1] * gui), Math.round(t.clip[2] * gui), Math.round(t.clip[3] * gui));
        }
        Kit.item(g, t.stack, left, top, size, 1);
        if (t.clip != null) g.disableScissor();
    }

    protected void item(ItemStack stack, float cx, float cy, float size) { things.add(new Thing(stack, cx, cy, size, clip)); }

    /** Um desenho quadrado feito de pontos, sempre em múltiplos do tamanho dele para nenhum ponto entortar. @param dots quantos pontos ele tem de lado. @return a largura */
    protected float picture(Identifier of, float x, float y, float size, int dots) {
        int px = Math.max(1, Math.round(size * k.unit() / dots)) * dots;
        pictures.add(new Picture(of, Math.round(x * k.unit()), Math.round(y * k.unit()), px));
        return px / k.unit();
    }

    protected float ease(String id, float target) { return ease(id, target, target); }

    /** Um valor que chega ao lugar aos poucos. @param from de onde ele parte na primeira vez */
    protected float ease(String id, float target, float from) {
        float now = Ease.follow(eases.getOrDefault(id, from), target, seconds, 25);
        eases.put(id, now);
        return now;
    }

    // ---- o que se clica

    /** @return se o mouse está em cima */
    protected boolean hit(String id, float x, float y, float w, float h, Zone zone, Runnable act) { return hit(id, x, y, w, h, zone, false, act, null); }

    protected boolean hit(String id, float x, float y, float w, float h, Zone zone, boolean drag, Runnable act, IntConsumer step) {
        Hit next = new Hit(id, x, y, w, h, clip, zone, drag, act, step);
        hits.add(next);
        return dragging != null ? dragging.equals(id) : next.has(mx, my);
    }

    private Hit find(String id) { return hits.stream().filter(p -> p.id.equals(id)).findFirst().orElse(null); }

    /** Para os testes: quem está com o teclado. */
    public String focused() { return focus; }

    protected boolean exists(String id) { return find(id) != null; }

    /** Onde clicar, em pontos da interface do jogo, ou nulo se não está à vista. Usado pelo teste. */
    public double[] spot(String name) {
        Hit p = find(name);
        if (p == null || !p.seen()) return null;
        float left = p.x, top = p.y, right = p.x + p.w, bottom = p.y + p.h;
        if (p.clip != null) {
            left = Math.max(left, p.clip[0]);
            top = Math.max(top, p.clip[1]);
            right = Math.min(right, p.clip[2]);
            bottom = Math.min(bottom, p.clip[3]);
        }
        double gui = back.unit() / minecraft.getWindow().getGuiScale();
        return new double[] {(left + right) / 2 * gui, (top + bottom) / 2 * gui};
    }

    /** O contorno de quem está com o teclado. */
    protected void ring(String id, float x, float y, float w, float h) {
        if (keyboard && focus.equals(id)) k.border(x - 2, y - 2, w + 4, h + 4, Kit.ACCENT);
    }

    // ---- as peças

    /** Uma parte que rola. Onde ela continua, some no fundo em vez de ser cortada. */
    protected void scrolling(String id, Scroller s, float x, float y, float w, float h, int ground, Content content) {
        s.x = x;
        s.y = y;
        s.w = w;
        s.h = h;
        scrolls.add(s);
        s.shown = Ease.follow(s.shown, s.target, seconds, 28);
        if (Math.abs(s.target - s.shown) < 0.25F) s.shown = s.target;
        clip = new float[] {x, y, x + w, y + h};
        k.clip(x, y, w, h);
        float total = content.draw(y - Math.round(s.shown * k.unit()) / k.unit());
        float fade = Math.min(FADE, h / 4);
        float above = Math.clamp(s.shown / fade, 0, 1), below = Math.clamp((total - h - s.shown) / fade, 0, 1);
        if (above > 0) k.fadeOut(x, y, w, fade, ground, above, true);
        if (below > 0) k.fadeOut(x, y + h - fade, w, fade, ground, below, false);
        k.ink.noClip();
        clip = null;
        s.max = Math.max(0, total - h);
        s.target = Math.clamp(s.target, 0, s.max);
        s.shown = Math.clamp(s.shown, 0, s.max);
        if (s.max <= 0) return;
        float thumb = Math.max(18, h * h / total);
        float at = y + (h - thumb) * s.shown / s.max;
        boolean over = hit(id + ":bar", x + w - 5, y, 6, h, null, true, () -> s.jump(Math.clamp((my - y - thumb / 2) / (h - thumb), 0, 1) * s.max), null);
        k.plate(x + w - 3, at, 2.5F, thumb, over ? Kit.FAINT : Kit.EDGE);
    }

    protected void toggle(String id, float x, float y, boolean on, Zone zone, Runnable act) {
        float at = ease(id + ":on", on ? 1 : 0);
        boolean over = hit(id, x - 4, y - 4, 28, 19, zone, act);
        k.toggle(x, y, at, over);
        ring(id, x, y, 20, 11);
    }

    protected float buttonWidth(String text, Tone tone) { return k.width(text, 8, tone == Tone.PRIMARY) + (tone == Tone.LINK ? 0 : 14); }

    /** @return a largura */
    protected float button(String id, String text, float x, float y, float most, Zone zone, Tone tone, Runnable act) {
        boolean strong = tone == Tone.PRIMARY;
        float pad = tone == Tone.LINK ? 0 : 7;
        String shown = k.fit(text, most - 2 * pad, 8, strong);
        float wide = k.width(shown, 8, strong) + 2 * pad;
        float glow = ease(id + ":hover", hit(id, x, y, wide, 15, zone, act) ? 1 : 0);
        if (tone == Tone.LINK) k.box(x, y + 12.5F, wide, k.block(), Kit.faded(Kit.SOFT, 0.3F + glow * 0.6F));
        else k.plate(x, y, wide, 15, strong ? Kit.mix(Kit.ACCENT, -1, glow * 0.25F) : Kit.mix(Kit.CONTROL, Kit.CONTROL_HOVER, glow));
        k.text(shown, x + pad, y + 3.5F, strong ? Kit.ON_ACCENT : tone == Tone.LINK ? Kit.SOFT : Kit.TEXT, 8, strong);
        ring(id, x, y, wide, 15);
        return wide;
    }

    /** Várias escolhas lado a lado, com a atual acesa. @param used a que está valendo no jogo, ou -1 */
    protected void chooser(String[] ids, String[] names, int now, int used, float x, float y, float w, Zone zone, IntConsumer pick) {
        float natural = 0;
        for (String n : names) natural += k.width(n, 8, true);
        float spare = (w - 4 - natural) / names.length;
        k.plate(x, y, w, 18, Kit.FIELD);
        float at = x + 2;
        for (int i = 0; i < names.length; i++) {
            int n = i;
            float wide = k.width(names[i], 8, true) + spare;
            boolean over = hit(ids[i], at, y, wide, 18, zone, () -> pick.accept(n));
            if (i == now) k.plate(at, y + 2, wide, 14, Kit.CONTROL_HOVER);
            int color = i == used ? Kit.ACCENT : i == now || over ? Kit.TEXT : Kit.SOFT;
            String shown = k.fit(names[i], wide - 2, 8, i == now);
            k.text(shown, at + (wide - k.width(shown, 8, i == now)) / 2, y + 5, color, 8, i == now);
            ring(ids[i], at, y + 2, wide, 14);
            at += wide;
        }
    }

    /** @param value o que está guardado; o texto muda na hora em que se digita */
    protected void field(String id, String value, String empty, float x, float y, float w, Zone zone, boolean wrong, int limit, Consumer<String> change) {
        boolean mine = edit != null && edit.id.equals(id);
        field(id, mine ? edit.input : new Input(value, limit), mine, empty, x, y, w, 15, 6, 6, 8, zone, wrong, () -> {
            if (edit == null || !edit.id.equals(id)) edit = new Edit(id, new Input(value, limit), change);
        });
    }

    protected void field(String id, Input input, boolean active, String empty, float x, float y, float w, float h, float left, float right, float size, Zone zone, boolean wrong, Runnable begin) {
        float room = w - left - right;
        String text = secret(id) ? "*".repeat(input.text().length()) : input.text();
        int cursor = active ? input.cursor() : 0;
        float shift = Math.max(0, k.width(text.substring(0, cursor), size, false) - room + 2);
        boolean over = hit(id, x, y, w, h, zone, () -> {
            begin.run();
            Input to = typing();
            if (to != null) to.put(letterAt(text, mx - x - left + shift, size), false);
        });
        k.plate(x, y, w, h, Kit.FIELD);
        k.border(x, y, w, h, wrong ? Kit.WARN : active ? Kit.ACCENT : over ? Kit.EDGE : Kit.LINE);
        if (!active) ring(id, x, y, w, h);
        float line = y + (h - size) / 2;
        if (text.isEmpty()) k.label(empty, x + left, line, room, Kit.FAINT, size, false);
        else if (!active) k.label(text, x + left, line, room, Kit.TEXT, size, false);
        else {
            int skip = 0; // o começo sai pela esquerda para o cursor continuar à vista
            while (skip < cursor && k.width(text.substring(skip, cursor), size, false) > room - 2) skip++;
            int end = text.length();
            while (end > cursor && k.width(text.substring(skip, end), size, false) > room) end--;
            if (input.from() != input.to()) {
                float a = k.width(text.substring(skip, Math.clamp(input.from(), skip, end)), size, false);
                float b = k.width(text.substring(skip, Math.clamp(input.to(), skip, end)), size, false);
                k.box(x + left + a, line - 2, b - a, size + 4, Kit.ACCENT_WASH);
            }
            k.text(text.substring(skip, end), x + left, line, Kit.TEXT, size, false);
            if (System.currentTimeMillis() / 530 % 2 == 0) k.box(x + left + k.width(text.substring(skip, cursor), size, false), line - 1.5F, k.block() / 2, size + 3, Kit.ACCENT);
        }
        if (text.isEmpty() && active && System.currentTimeMillis() / 530 % 2 == 0) k.box(x + left - 1.5F, line - 1.5F, k.block() / 2, size + 3, Kit.ACCENT);
    }

    private int letterAt(String text, float x, float size) {
        int i = 0;
        while (i < text.length() && k.width(text.substring(0, i + 1), size, false) - k.width(text.substring(i, i + 1), size, false) / 2 < x) i++;
        return i;
    }

    /** Um número que se arrasta, se ajusta com as setas ou se digita. @return a altura */
    protected float slider(String id, String label, double least, double most, double step, double now, DoubleFunction<String> show, float x, float y, float w, DoubleConsumer set) {
        DoubleConsumer snap = v -> set.accept(Math.clamp(Math.round((least + Math.round((v - least) / step) * step) * 1000) / 1000.0, least, most));
        String typed = id + ":n";
        boolean typing = edit != null && edit.id.equals(typed);
        String value = show.apply(now);
        float wide = typing ? 40 : k.width(value, 8.5F, true);
        k.label(label, x, y, w - wide - 8, Kit.TEXT, 8.5F, false);
        if (typing) field(typed, "", "", x + w - 40, y - 3.5F, 40, null, false, 12, v -> { });
        else {
            boolean over = hit(typed, x + w - wide - 3, y - 3, wide + 6, 14, null, () -> edit = new Edit(typed, new Input("", 12), v -> {
                String clean = v.replace(',', '.').replaceAll("[^0-9.-]", "");
                if (!clean.matches("-?\\d+(\\.\\d*)?")) return;
                double n = Double.parseDouble(clean);
                snap.accept(value.endsWith("%") ? n / 100 : n);
            }));
            k.text(value, x + w - wide, y, over ? Kit.ACCENT : Kit.TEXT, 8.5F, true);
        }
        float part = (float) Math.clamp((now - least) / (most - least), 0, 1);
        float track = y + 16;
        boolean over = hit(id, x - 3, y + 11, w + 6, 12, Zone.DETAIL, true, () -> snap.accept(least + Math.clamp((mx - x - 3) / (w - 6), 0, 1) * (most - least)), by -> snap.accept(now + by * step));
        k.track(x, track - 1, w, part, true, over);
        ring(id, x, track - 4, w, 9);
        return 24;
    }

    /** Diz algo no pé da janela por um momento. */
    protected void toast(String text) {
        message = text;
        messageAt = System.currentTimeMillis();
    }

    protected void toastBar(float x, float bottom, float w) {
        float alpha = ease("toast", System.currentTimeMillis() - messageAt < TOAST ? 1 : 0, 0);
        if (alpha <= 0.02F) return;
        k = front;
        String shown = k.fit(message, w - 60, 8.5F, false);
        float wide = k.width(shown, 8.5F, false) + 24;
        float left = x + (w - wide) / 2, top = bottom - 34 + (1 - alpha) * 6;
        k.window(left, top, wide, 22, Kit.MENU, alpha);
        k.text(shown, left + 12, top + 6.75F, Kit.faded(Kit.TEXT, alpha), 8.5F, false);
        k = back;
    }

    // ---- teclado

    /** Quem recebe as letras agora, ou nulo. */
    protected Input typing() { return edit == null ? null : edit.input; }

    /** O texto de {@link #typing} mudou. */
    protected void typed() { if (edit != null) edit.change.accept(edit.input.text()); }

    private List<Hit> stops(Zone only) {
        return hits.stream().filter(p -> p.zone != null && (only == null || p.zone == only)).sorted(java.util.Comparator.comparing(Hit::zone)).toList();
    }

    protected boolean first(Zone zone) {
        List<Hit> all = stops(zone);
        if (all.isEmpty()) return false;
        focusOn(all.getFirst().id);
        return true;
    }

    protected void focusOn(String id) {
        keyboard = true;
        focus = id;
        revealFocus = true;
    }

    protected void tab() {
        List<Hit> all = stops(null);
        if (all.isEmpty()) return;
        int now = -1;
        for (int i = 0; i < all.size(); i++) if (all.get(i).id.equals(focus)) now = i;
        focusOn(all.get(Math.floorMod(now + (minecraft.hasShiftDown() ? -1 : 1), all.size())).id);
    }

    /** Anda dentro da área em que o foco está. */
    private void walk(int by) {
        Hit now = find(focus);
        List<Hit> all = now == null || now.zone == null ? List.of() : stops(now.zone);
        if (all.isEmpty()) return;
        focusOn(all.get(Math.clamp(all.indexOf(now) + by, 0, all.size() - 1)).id);
    }

    /** Traz para a vista o controle em que o teclado chegou. @param top onde o conteúdo começa */
    protected void follow(Scroller s, float top, float height, Zone zone) {
        if (!revealFocus) return;
        Hit now = find(focus);
        if (now == null) return;
        revealFocus = false;
        if (now.zone == zone) s.reveal(now.y - top - 4, now.y + now.h - top + 4, height);
    }

    /** As teclas de quem está em um controle. @return falso se a tecla não é daqui */
    protected boolean control(KeyEvent event) {
        Hit now = find(focus);
        switch (event.key()) {
            case GLFW.GLFW_KEY_UP -> walk(-1);
            case GLFW.GLFW_KEY_DOWN -> walk(1);
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_RIGHT -> {
                int by = event.key() == GLFW.GLFW_KEY_LEFT ? -1 : 1;
                if (now != null && now.step != null) now.step.accept(by);
                else walk(by);
            }
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> { if (now != null) now.act.run(); }
            default -> { return false; }
        }
        keyboard = true;
        return true;
    }

    /** As teclas de edição de um texto. @return falso se não era uma delas */
    protected boolean write(Input input, KeyEvent event) {
        boolean shift = event.hasShiftDown() || minecraft.hasShiftDown();
        String before = input.text();
        if (event.isSelectAll()) input.selectAll();
        else if (event.isCopy()) copy(input);
        else if (event.isCut()) {
            copy(input);
            input.type("");
        } else if (event.isPaste()) input.type(minecraft.keyboardHandler.getClipboard());
        else switch (event.key()) {
            case GLFW.GLFW_KEY_BACKSPACE -> input.erase(-1);
            case GLFW.GLFW_KEY_DELETE -> input.erase(1);
            case GLFW.GLFW_KEY_LEFT -> input.move(-1, shift);
            case GLFW.GLFW_KEY_RIGHT -> input.move(1, shift);
            case GLFW.GLFW_KEY_HOME -> input.home(shift);
            case GLFW.GLFW_KEY_END -> input.end(shift);
            default -> { return false; }
        }
        if (!before.equals(input.text())) typed();
        return true;
    }

    /** Um campo que mostra só quantas letras há e nunca é copiado. */
    protected boolean secret(String id) { return false; }

    private void copy(Input input) {
        if (edit != null && edit.input == input && secret(edit.id)) return;
        if (!input.selected().isEmpty()) minecraft.keyboardHandler.setClipboard(input.selected());
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        Input input = typing();
        if (input == null) return false;
        input.type(event.codepointAsString());
        typed();
        return true;
    }

    // ---- mouse

    private void pointer(double x, double y) {
        double gui = minecraft.getWindow().getGuiScale() / back.unit();
        mx = (float) (x * gui);
        my = (float) (y * gui);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        pointer(event.x(), event.y());
        keyboard = false;
        if (event.button() != 0) return false;
        Hit found = null;
        for (Hit p : hits) if (p.has(mx, my)) found = p; // o último desenhado está por cima
        if (edit != null && (found == null || !found.id.equals(edit.id))) edit = null;
        pressed(found == null ? "" : found.id);
        if (found == null) return false;
        if (found.zone != null) focus = found.id;
        if (found.drag) dragging = found.id;
        found.act.run();
        if (!found.drag && !found.id.equals("list")) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        return true;
    }

    /** O que foi clicado, antes de reagir; vazio se foi no nada. */
    protected void pressed(String id) { }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging == null) return false;
        pointer(event.x(), event.y());
        Hit held = find(dragging);
        if (held != null) held.act.run();
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = null;
        return true;
    }

    /** O que rola com o mouse fora de qualquer lista, ou nulo. */
    protected Scroller main() { return null; }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        pointer(x, y);
        Scroller to = main();
        for (Scroller s : scrolls) if (s.max > 0 && s.has(mx, my)) to = s;
        if (to != null) to.by((float) -scrollY * WHEEL);
        return true;
    }

    // ---- a tela

    @Override
    public boolean closed() { return true; }

    @Override
    public void onClose() { minecraft.gui.setScreen(parent); }

    @Override
    public boolean isPauseScreen() { return false; }
}
