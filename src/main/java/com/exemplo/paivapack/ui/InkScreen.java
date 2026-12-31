package com.exemplo.paivapack.ui;

import com.exemplo.paivapack.core.Ease;
import com.exemplo.paivapack.core.Input;
import com.exemplo.paivapack.hud.Curtain;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/** A base das telas cheias do mod: o fundo escuro, os lugares de clique, a rolagem, um campo de texto e a nota que segue o mouse. */
public abstract class InkScreen extends Screen implements Curtain {
    private record Spot(String name, float x, float y, float w, float h, Runnable action) {
        boolean has(double px, double py) { return px >= x && px < x + w && py >= y && py < y + h; }
    }
    private record Picture(Pictures.Photo of, float x, float y, float width, float height, float top, float bottom) {
        /** Só as linhas da foto que estão dentro da janela da lista. */
        void show(GuiGraphicsExtractor g, float gui) {
            int from = Math.clamp(Math.round((top - y) / height * of.height()), 0, of.height());
            int to = Math.clamp(Math.round((bottom - y) / height * of.height()), from, of.height());
            if (to == from) return;
            g.pose().pushMatrix();
            g.pose().translate(x / gui, (y + from * height / of.height()) / gui);
            g.pose().scale(width / of.width() / gui, height / of.height() / gui);
            g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, of.id(), 0, 0, 0, from, of.width(), to - from, of.width(), of.height());
            g.pose().popMatrix();
        }
    }

    private final List<Picture> pictures = new java.util.ArrayList<>();
    private record Thing(ItemStack stack, float x, float y, float size, boolean count) { }

    private final Ink back = new Ink();
    protected final Ink ink = new Ink();
    private final Ink above = new Ink();
    private final List<Spot> spots = new ArrayList<>();
    private final List<Thing> things = new ArrayList<>();
    protected final Screen parent;
    private final long opened = System.nanoTime();
    private long entered = opened;
    private long lastFrame = opened;
    protected float seconds;
    /** O tamanho de uma unidade do desenho: 1 em uma tela de 1920 por 1080. */
    protected float s;
    protected float w;
    protected float h;
    protected float mx;
    protected float my;
    protected float scroll;
    protected float scrollTo;
    /** Até onde a rolagem vai; quem desenha a página conta. */
    protected float furthest;
    protected Input input;
    /** O campo que está sendo escrito; nulo quando a tela só tem um. */
    protected String typing;
    private Consumer<String> submit;
    private List<String> tip = List.of();
    private ItemStack tipItem = ItemStack.EMPTY;
    private float clipTop;
    private float clipBottom;

    protected InkScreen(String title, Screen parent) {
        super(Component.literal(title));
        this.parent = parent;
    }

    @Override
    public boolean closed() { return true; }

    /** Para os testes: o meio de um lugar de clique, nas medidas do jogo. */
    public double[] spot(String name) {
        double gui = minecraft.getWindow().getGuiScale();
        return spots.stream().filter(p -> p.name.equals(name)).findFirst()
                .map(p -> new double[] {(p.x + p.w / 2) / gui, (p.y + p.h / 2) / gui}).orElse(null);
    }

    protected abstract void draw(GuiGraphicsExtractor g);

    /** O que fica por cima dos itens. */
    protected void drawAbove(Ink top) { }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) { }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        seconds = Math.min(0.1F, (now - lastFrame) / 1e9F);
        lastFrame = now;
        var window = minecraft.getWindow();
        s = Ink.screens();
        w = window.getWidth();
        h = window.getHeight();
        mx = (float) (minecraft.mouseHandler.xpos() * w / window.getScreenWidth());
        my = (float) (minecraft.mouseHandler.ypos() * h / window.getScreenHeight());
        spots.clear();
        things.clear();
        tip = List.of();
        tipItem = ItemStack.EMPTY;
        clipTop = 0;
        clipBottom = h;
        scrollTo = Math.clamp(scrollTo, 0, Math.max(0, furthest));
        scroll = Ease.follow(scroll, scrollTo, seconds, 18);
        back.start();
        back.rect(0, 0, w, h, Colors.argb(PaivaPack.config().menuDark * Ease.expoOut(age(opened) / 0.45F), Colors.BLACK));
        back.show(g); // antes de tudo: o boneco do jogador entra na tela na hora em que é pedido
        ink.start();
        pictures.clear();
        draw(g);
        float gui = window.getGuiScale();
        for (Picture p : pictures) p.show(g, gui);
        ink.show(g);
        for (Thing t : things) {
            g.pose().pushMatrix();
            g.pose().translate(t.x / gui, t.y / gui);
            g.pose().scale(t.size / 16 / gui);
            g.item(t.stack, 0, 0);
            g.pose().popMatrix();
        }
        above.start();
        for (Thing t : things) {
            if (!t.count || t.stack.getCount() < 2) continue;
            Type type = Style.LABEL.at(s);
            String n = "" + t.stack.getCount();
            above.shaded(type, n, t.x + t.size - type.width(n) + 3 * s, t.y + t.size + 2 * s, 0xFFFFFFFF);
        }
        drawAbove(above);
        if (!tip.isEmpty()) note();
        above.show(g);
        if (!tipItem.isEmpty()) g.setTooltipForNextFrame(font, tipItem, mouseX, mouseY);
    }

    private void note() {
        Type type = Style.DETAIL.at(s);
        float wide = 0;
        for (String line : tip) wide = Math.max(wide, type.width(line));
        float boxW = wide + 28 * s;
        float boxH = tip.size() * 21 * s + 18 * s;
        float x = Math.min(mx + 16 * s, w - boxW - 8 * s);
        float y = Math.min(my + 14 * s, h - boxH - 8 * s);
        above.round(x, y, boxW, boxH, 10 * s, 0xF2161616);
        above.ring(x, y, boxW, boxH, 10 * s, line(), Colors.argb(0.16, Colors.WHITE));
        for (int i = 0; i < tip.size(); i++) above.text(type, tip.get(i), x + 14 * s, y + (24 + i * 21) * s, Colors.argb(1, i == 0 ? Colors.WHITE : 0xBDBDBD));
    }

    protected static float age(long since) { return (System.nanoTime() - since) / 1e9F; }

    /** Uma página nova: volta ao começo e entra de novo. */
    protected void enter() {
        entered = System.nanoTime();
        scroll = scrollTo = 0;
    }

    /** Quanto da entrada já passou para o pedaço de número {@code order}, de 0 a 1. */
    protected float arrive(int order) { return Ease.expoOut((age(entered) - 0.05F - Math.min(order, 14) * 0.022F) / 0.45F); }

    protected int line() { return Math.max(1, Math.round(s)); }

    protected boolean over(float x, float y, float width, float height) {
        return mx >= x && mx < x + width && my >= Math.max(y, clipTop) && my < Math.min(y + height, clipBottom);
    }

    protected boolean spot(String name, float x, float y, float width, float height, Runnable action) {
        float top = Math.max(y, clipTop);
        float bottom = Math.min(y + height, clipBottom);
        if (bottom <= top) return false;
        spots.add(new Spot(name, x, top, width, bottom - top, action));
        return over(x, y, width, height);
    }

    /** Daqui em diante, desenho e clique só valem entre estas duas alturas. */
    protected void window(float top, float bottom) {
        clipTop = top;
        clipBottom = bottom;
        ink.clip(0, top, w, bottom - top);
    }

    protected void noWindow() {
        clipTop = 0;
        clipBottom = h;
        ink.noClip();
    }

    protected void item(ItemStack stack, float x, float y, float size, boolean count) {
        if (y >= clipTop && y + size <= clipBottom + 1) things.add(new Thing(stack, x, y, size, count));
    }

    /** Uma foto embaixo dos textos. @param of nula enquanto ela é lida */
    protected void picture(Pictures.Photo of, float x, float y, float width, float height) {
        if (of != null && y + height > clipTop && y < clipBottom) pictures.add(new Picture(of, x, y, width, height, clipTop, clipBottom));
    }

    protected void tip(List<String> lines) { tip = lines; }

    protected void tip(ItemStack item) { tipItem = item; }

    protected boolean pill(String name, String text, float x, float y, float width, float height, boolean on, Runnable action) {
        boolean over = spot(name, x, y, width, height, action);
        if (on) ink.round(x, y, width, height, height / 2, 0xFFFFFFFF);
        else ink.ring(x, y, width, height, height / 2, line(), Colors.argb(over ? 1 : 0.34, Colors.WHITE));
        Type type = Style.LABEL.at(s);
        ink.text(type, text, x + (width - type.width(text)) / 2, y + height / 2 + 4.6F * s, on ? 0xFF000000 : Colors.argb(1, over ? Colors.WHITE : 0xD0D0D0));
        return over;
    }

    protected float pillWidth(String text) { return Style.LABEL.at(s).width(text) + 30 * s; }

    /** Uma palavra que se clica, sem caixa: branca quando está escolhida. */
    protected float word(String name, String text, float x, float base, boolean on, Runnable action) {
        Type type = Style.BODY.at(s);
        float width = type.width(text);
        boolean over = spot(name, x - 6 * s, base - 19 * s, width + 12 * s, 27 * s, action);
        ink.text(type, text, x, base, Colors.argb(1, on || over ? Colors.WHITE : Colors.DIM));
        return x + width;
    }

    /** O título grande que sobe na entrada da página. */
    protected void title(Style style, String text, float x, float base, int color) {
        Type type = style.at(s);
        float step = type.width("M") * 1.35F;
        float up = Ease.expoOut(age(entered) / 0.6F);
        ink.clip(0, base - step, w, step * 1.35F);
        ink.text(type, text, x, base + (1 - up) * step * 1.2F, Colors.argb(1, color));
        ink.noClip();
    }

    protected void bar(float x, float y, float width, float part, int color, double alpha) {
        float thick = Math.max(2, 2 * s);
        ink.rect(x, y, width, thick, Colors.argb(0.12 * alpha, Colors.WHITE));
        ink.rect(x, y, width * Math.clamp(part, 0, 1), thick, Colors.argb(0.9 * alpha, color));
    }

    protected void rail(float x, float top, float bottom, float content) {
        float seen = bottom - top;
        if (content <= seen + 1) return;
        float size = Math.max(30 * s, seen * seen / content);
        ink.rect(x, top, line(), seen, Colors.argb(0.13, Colors.WHITE));
        ink.rect(x, top + (seen - size) * scroll / (content - seen), line(), size, Colors.argb(0.8, Colors.WHITE));
    }

    /** O campo de texto da tela; só existe um por tela. */
    protected void field(String name, String value, String empty, float x, float y, float width, int limit, Consumer<String> done) {
        boolean mine = input != null && (typing == null || typing.equals(name));
        boolean over = spot(name, x, y, width, 36 * s, () -> {
            if (!mine) input = null;
            focus(value, limit, done);
            typing = name;
        });
        Type type = Style.BODY.at(s);
        float base = y + 23 * s;
        ink.rect(x, y + 34 * s, width, line(), Colors.argb(mine ? 1 : over ? 0.55 : 0.2, Colors.WHITE));
        if (!mine) {
            ink.text(type, type.fit(value.isEmpty() ? empty : value, width), x, base, Colors.argb(1, value.isEmpty() ? 0x7C7C7C : Colors.WHITE));
            return;
        }
        String text = input.text();
        if (text.isEmpty()) ink.text(type, type.fit(empty, width), x + 4 * s, base, Colors.argb(1, 0x7C7C7C));
        int skip = 0; // o começo sai pela esquerda para o cursor continuar à vista
        while (type.width(text.substring(skip, Math.max(skip, input.cursor()))) > width - 4 * s) skip++;
        if (input.from() != input.to()) {
            float a = type.width(text.substring(skip, Math.max(skip, input.from())));
            float b = Math.min(width, type.width(text.substring(skip, Math.max(skip, input.to()))));
            ink.rect(x + a, base - 15 * s, b - a, 20 * s, Colors.argb(0.28, Colors.WHITE));
        }
        String rest = text.substring(skip);
        while (type.width(rest) > width) rest = rest.substring(0, rest.length() - 1);
        ink.text(type, rest, x, base, 0xFFFFFFFF);
        if (System.currentTimeMillis() % 1000 < 550) {
            ink.rect(x + type.width(text.substring(skip, input.cursor())) + 1, base - 14 * s, line(), 18 * s, 0xFFFFFFFF);
        }
    }

    protected void focus(String value, int limit, Consumer<String> done) {
        typing = null;
        if (input == null) input = new Input(value, limit);
        submit = done;
    }

    /** O texto mudou enquanto se digita. */
    protected void typed(String text) { }

    protected void link(String address) { ConfirmLinkScreen.confirmLinkNow(this, address); }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double gui = minecraft.getWindow().getGuiScale();
        double x = event.x() * gui;
        double y = event.y() * gui;
        if (event.button() != 0) return false;
        for (Spot p : spots.reversed()) {
            if (!p.has(x, y)) continue;
            p.action.run();
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            return true;
        }
        input = null;
        return false;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        scrollTo = Math.clamp(scrollTo - (float) scrollY * 96 * s, 0, Math.max(0, furthest));
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (input == null) return false;
        input.type(event.codepointAsString());
        typed(input.text());
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
            if (input != null) input = null;
            else onClose();
            return true;
        }
        if (input == null) return key(event.key());
        boolean shift = minecraft.hasShiftDown();
        String before = input.text();
        if (event.isSelectAll()) input.selectAll();
        else if (event.isCopy() || event.isCut()) {
            if (!input.selected().isEmpty()) minecraft.keyboardHandler.setClipboard(input.selected());
            if (event.isCut()) input.type("");
        } else if (event.isPaste()) input.type(minecraft.keyboardHandler.getClipboard());
        else switch (event.key()) {
            case GLFW.GLFW_KEY_BACKSPACE -> input.erase(-1);
            case GLFW.GLFW_KEY_DELETE -> input.erase(1);
            case GLFW.GLFW_KEY_LEFT -> input.move(-1, shift);
            case GLFW.GLFW_KEY_RIGHT -> input.move(1, shift);
            case GLFW.GLFW_KEY_HOME -> input.home(shift);
            case GLFW.GLFW_KEY_END -> input.end(shift);
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> {
                String text = input.text();
                input = null;
                submit.accept(text);
                return true;
            }
            default -> { }
        }
        if (!input.text().equals(before)) typed(input.text());
        return true;
    }

    /** Uma tecla sem nenhum campo de texto aberto. */
    protected boolean key(int key) { return false; }

    @Override
    public void onClose() { minecraft.gui.setScreen(parent); }

    @Override
    public boolean isPauseScreen() { return false; }
}
