package com.exemplo.paivapack.ui;

import com.exemplo.paivapack.core.TitleList;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Kit;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.performance.Startup;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;

/** As telas do próprio jogo (opções, mundos, servidores, Esc) com a interface do mod: as peças do {@link Kit} no lugar da pedra. Só o desenho muda. */
public final class GameButtons {
    private static final boolean TAKEN = TitleList.taken(FabricLoader.getInstance()::isModLoaded);
    /** Quanto da altura do botão a letra ocupa, em medidas do texto comum. */
    private static final float LETTER = 0.0235F;
    /** O título é um pouco maior que a letra de um botão de altura comum, que tem 20. */
    private static final int TITLE = 25;
    /** O fundo de um botão: escuro o bastante para ler por cima de qualquer coisa. */
    private static final int REST = 0xA6130A28;
    private static final int OVER = 0xC73A2077;
    private static final int OFF = 0x59100822;
    /** Em medidas da interface do jogo. */
    private static final float ROUND = 4;
    private static final float EDGE = 0.5F;
    private static final int AROUND = 14;
    /** A dica do jogo é uma imagem maior que a moldura que se vê. */
    private static final int TOOLTIP = 9;

    /** Cada botão aparece uma vez por quadro, então cada um tem o seu desenho. */
    private record Drawn(Ink shape, Ink text) { }

    private static final Map<AbstractWidget, Drawn> drawn = new WeakHashMap<>();
    /** As outras peças não dizem de quem são: cada uma usa o próximo desenho da roda, que é maior do que uma tela cheia. */
    private static final Ink[] pieces = new Ink[256];
    private static int next;
    private static Screen seen;
    private static boolean game;
    private static boolean writes;
    /** De quem é a forma que acabou de sair: a letra só vai no mesmo botão, logo depois dela. */
    private static GuiGraphicsExtractor pen;
    private static AbstractWidget owner;

    private GameButtons() { }

    /** Só nas telas do jogo. Baús e telas de outros mods ficam como estão. */
    public static boolean on() {
        if (TAKEN || !Startup.config().ownButtons) return false;
        Screen now = Minecraft.getInstance().gui.screen();
        if (now != seen) {
            seen = now;
            String name = now == null ? "" : now.getClass().getName();
            game = (name.startsWith("net.minecraft.") || name.startsWith("com.mojang.")) && !(now instanceof AbstractContainerScreen) && !(now instanceof ChatScreen);
            writes = game && !name.startsWith("net.minecraft.client.gui.screens.inventory.");
        }
        return game;
    }

    /** Placas e livros têm a medida da letra do jogo: o que se escreve ali é o que os outros vão ler. */
    public static boolean writes() { return on() && writes; }

    /** @param value até onde o controle está cheio, ou zero em um botão comum; @return falso se o desenho do jogo é que vale */
    public static boolean shape(GuiGraphicsExtractor g, AbstractWidget b, double value) {
        if (!on()) return false;
        pen = g;
        owner = b;
        boolean lit = b.active && b.isHoveredOrFocused();
        Ink ink = of(b).shape.start();
        ink.fade(b.getAlpha());
        float gui = gui();
        float x = b.getX() * gui;
        float y = b.getY() * gui;
        float w = b.getWidth() * gui;
        float h = b.getHeight() * gui;
        ink.round(x, y, w, h, ROUND * gui, !b.active ? OFF : lit ? OVER : REST);
        if (value > 0) {
            ink.clip(x, y, (float) (w * Math.min(1, value)), h);
            ink.round(x, y, w, h, ROUND * gui, Kit.faded(Kit.VIOLET, lit ? 0.72F : 0.5F));
            ink.noClip();
        }
        ink.ring(x, y, w, h, ROUND * gui, line(gui), lit ? Kit.ACCENT : b.active ? Kit.EDGE : Kit.faded(Kit.EDGE, 0.5F));
        if (lit && b instanceof net.minecraft.client.gui.components.AbstractSliderButton) { // parado, ele cortaria o texto
            float pin = Math.max(2, Math.round(2 * gui));
            float at = x + gui + (float) Math.clamp(value, 0, 1) * (w - 2 * gui - pin);
            ink.round(at, y + 4 * gui, pin, h - 8 * gui, pin / 2, Kit.TEXT);
        }
        ink.show(g, g.scissorStack.peek());
        return true;
    }

    /** Um campo de escrever. */
    public static boolean field(GuiGraphicsExtractor g, AbstractWidget b) {
        if (!on()) return false;
        plate(g, of(b).shape.start(), b.getX(), b.getY(), b.getWidth(), b.getHeight(), 0xB3070312, b.isFocused() ? Kit.ACCENT : Kit.EDGE);
        return true;
    }

    /** As peças que o jogo desenha com uma imagem. @return falso se esta é dele */
    public static boolean piece(GuiGraphicsExtractor g, Identifier image, int x, int y, int w, int h) {
        if (!on() || !image.getNamespace().equals(Identifier.DEFAULT_NAMESPACE)) return false;
        switch (image.getPath()) {
            case "textures/gui/menu_background.png" -> { } // o céu já vem escurecido
            case "textures/gui/inworld_menu_background.png" -> g.fill(x, y, x + w, y + h, 0x8C0A0518);
            case "textures/gui/menu_list_background.png", "textures/gui/inworld_menu_list_background.png" -> g.fill(x, y, x + w, y + h, 0x59070312);
            case "textures/gui/tab_header_background.png" -> g.fill(x, y, x + w, y + h, 0x73070312);
            case "textures/gui/header_separator.png", "textures/gui/inworld_header_separator.png" -> g.fill(x, y + h - 1, x + w, y + h, 0x406D43D6);
            case "textures/gui/footer_separator.png", "textures/gui/inworld_footer_separator.png" -> g.fill(x, y, x + w, y + 1, 0x406D43D6);
            case "widget/scroller_background" -> plate(g, ink(), x + 1, y, w - 2, h, 0x66060210, 0);
            case "widget/scroller" -> plate(g, ink(), x + 1, y, w - 2, h, Kit.VIOLET, 0);
            case "widget/tab" -> tab(g, x, y, w, h, 0x73130A28, Kit.faded(Kit.EDGE, 0.6F));
            case "widget/tab_highlighted" -> tab(g, x, y, w, h, OVER, Kit.EDGE);
            case "widget/tab_selected", "widget/tab_selected_highlighted" -> tab(g, x, y, w, h, 0xE02A1656, Kit.RIM);
            case "widget/checkbox", "widget/checkbox_highlighted" -> plate(g, ink(), x, y, w, h, REST, image.getPath().endsWith("ted") ? Kit.ACCENT : Kit.EDGE);
            case "widget/checkbox_selected", "widget/checkbox_selected_highlighted" -> {
                Kit kit = new Kit(ink());
                kit.size(gui());
                kit.plate(x, y, w, h, Kit.VIOLET);
                if (image.getPath().endsWith("highlighted")) kit.border(x, y, w, h, Kit.ACCENT);
                kit.glyph(Kit.Glyph.CHECK, x + w / 2F, y + h / 2F, Kit.TEXT);
                kit.ink.show(g, g.scissorStack.peek());
            }
            case "tooltip/background" -> plate(g, ink(), x + TOOLTIP, y + TOOLTIP, w - 2 * TOOLTIP, h - 2 * TOOLTIP, 0xF7180D33, Kit.RIM);
            case "tooltip/frame" -> { }
            default -> { return false; }
        }
        return true;
    }

    /** O que está escolhido em uma lista. */
    public static boolean chosen(GuiGraphicsExtractor g, int left, int top, int right, int bottom) {
        if (!on()) return false;
        plate(g, ink(), left, top, right - left, bottom - top, 0x736D43D6, Kit.ACCENT);
        return true;
    }

    /** A janela do Esc, em volta do título e dos botões. Um botão pequeno que outro mod ponha no canto fica fora dela. */
    public static void window(GuiGraphicsExtractor g, Screen screen) {
        if (!on()) return;
        int left = Integer.MAX_VALUE, top = Integer.MAX_VALUE, right = 0, bottom = 0;
        for (AbstractWidget b : Screens.getWidgets(screen)) {
            if (!b.visible) continue;
            boolean title = b instanceof net.minecraft.client.gui.components.StringWidget;
            if (!title && (b.getWidth() < 90 || Math.abs(b.getX() + b.getWidth() / 2 - screen.width / 2) > 110)) continue;
            top = Math.min(top, b.getY());
            if (title) continue;
            left = Math.min(left, b.getX());
            right = Math.max(right, b.getRight());
            bottom = Math.max(bottom, b.getBottom());
        }
        if (right == 0) return;
        Kit kit = new Kit(ink());
        kit.size(gui());
        float up = Math.max(4, top - AROUND);
        kit.window(left - AROUND, up, right - left + 2 * AROUND, Math.min(screen.height - 4, bottom + AROUND) - up, Kit.GLASS, 0.92F);
        kit.ink.show(g);
    }

    private static void tab(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int edge) {
        // Só o alto da aba é redondo: o resto passa da borda e é cortado
        float gui = gui();
        Ink ink = ink();
        ink.clip(x * gui, y * gui, w * gui, h * gui);
        ink.round(x * gui, y * gui, w * gui, (h + 8) * gui, ROUND * gui, fill);
        ink.ring(x * gui, y * gui, w * gui, (h + 8) * gui, ROUND * gui, line(gui), edge);
        ink.noClip();
        ink.show(g, g.scissorStack.peek());
    }

    private static void plate(GuiGraphicsExtractor g, Ink ink, float x, float y, float w, float h, int fill, int edge) {
        float gui = gui();
        float r = Math.min(ROUND, Math.min(w, h) / 2) * gui;
        ink.round(x * gui, y * gui, w * gui, h * gui, r, fill);
        if (edge != 0) ink.ring(x * gui, y * gui, w * gui, h * gui, r, line(gui), edge);
        ink.show(g, g.scissorStack.peek());
    }

    private static Ink ink() {
        next = (next + 1) % pieces.length;
        if (pieces[next] == null) pieces[next] = new Ink();
        return pieces[next].start();
    }

    private static float gui() { return Minecraft.getInstance().getWindow().getGuiScale(); }

    /** O texto do botão que acabou de ser desenhado. @return falso se é melhor o jogo escrever: cor própria, outro alfabeto ou texto que não cabe */
    public static boolean label(AbstractWidget b, Component message) {
        GuiGraphicsExtractor g = owner == b ? pen : null;
        pen = null;
        owner = null;
        // Apagado, o botão traz a cor cinza do jogo, e a do mod vale no lugar
        if (g == null || !on() || b.active && colored(message)) return false;
        float gui = Minecraft.getInstance().getWindow().getGuiScale();
        float h = b.getHeight() * gui;
        Type type = Style.BODY.at(h * LETTER);
        String text = message.getString();
        float wide = type.width(text);
        if (wide > b.getWidth() * gui - h * 0.5F || !text.codePoints().allMatch(type::knows)) return false;
        Ink ink = of(b).text.start();
        ink.text(type, text, b.getX() * gui + (b.getWidth() * gui - wide) / 2, b.getY() * gui + h * 0.62F,
                Kit.faded(b.active ? Kit.TEXT : Kit.FAINT, b.getAlpha() * (b.active ? 1 : 0.6F)));
        ink.show(g, g.scissorStack.peek()); // nas listas que rolam, o que passa da borda não aparece
        return true;
    }

    /** O título de uma tela ou de uma parte da lista. */
    public static boolean words(GuiGraphicsExtractor g, AbstractWidget b) {
        if (!on() || colored(b.getMessage())) return false;
        var window = Minecraft.getInstance().getWindow();
        float gui = window.getGuiScale();
        Type type = Style.BODY.at(TITLE * gui * LETTER);
        String text = b.getMessage().getString();
        if (text.isBlank() || !text.codePoints().allMatch(type::knows)) return false;
        float wide = type.width(text);
        float room = b.getWidth() * gui;
        boolean middle = Math.abs(b.getX() + b.getWidth() / 2F - window.getGuiScaledWidth() / 2F) < 2;
        if (!middle && wide > room + 2) return false;
        Ink ink = of(b).text.start();
        ink.shaded(type, text, b.getX() * gui + (middle ? (room - wide) / 2 : 0), (b.getY() + b.getHeight() / 2F) * gui + TITLE * gui * 0.12F, Kit.faded(Kit.TEXT, b.getAlpha()));
        ink.show(g, g.scissorStack.peek());
        return true;
    }

    private static Drawn of(AbstractWidget b) { return drawn.computeIfAbsent(b, x -> new Drawn(new Ink(), new Ink())); }

    private static int line(float gui) { return Math.max(1, Math.round(gui * EDGE)); }

    private static boolean colored(FormattedText message) {
        return message.visit((style, text) -> style.isEmpty() ? Optional.empty() : Optional.of(true), net.minecraft.network.chat.Style.EMPTY).isPresent();
    }
}
