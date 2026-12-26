package com.exemplo.paivapack.ui;

import com.exemplo.paivapack.core.TitleList;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.performance.Startup;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;

/** Os botões das telas do próprio jogo (opções, mundos, servidores, Esc) com a cara do mod: linha fina no lugar da pedra. Só o desenho muda. */
public final class GameButtons {
    private static final boolean TAKEN = TitleList.taken(FabricLoader.getInstance()::isModLoaded);
    /** Quanto da altura do botão a letra ocupa, em medidas do texto comum. */
    private static final float LETTER = 0.0235F;
    /** O título é um pouco maior que a letra de um botão de altura comum, que tem 20. */
    private static final int TITLE = 23;

    /** Cada botão aparece uma vez por quadro, então cada um tem o seu desenho. */
    private record Drawn(Ink shape, Ink text) { }

    private static final Map<AbstractWidget, Drawn> drawn = new WeakHashMap<>();
    private static Screen seen;
    private static boolean game;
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
            game = (name.startsWith("net.minecraft.") || name.startsWith("com.mojang.")) && !(now instanceof AbstractContainerScreen);
        }
        return game;
    }

    /** @param value até onde o controle está cheio, ou zero em um botão comum; @return falso se o desenho do jogo é que vale */
    public static boolean shape(GuiGraphicsExtractor g, AbstractWidget b, double value) {
        if (!on()) return false;
        pen = g;
        owner = b;
        float gui = Minecraft.getInstance().getWindow().getGuiScale();
        float x = b.getX() * gui;
        float y = b.getY() * gui;
        float w = b.getWidth() * gui;
        float h = b.getHeight() * gui;
        boolean lit = b.active && b.isHoveredOrFocused();
        double shown = b.getAlpha();
        Ink ink = of(b).shape.start();
        ink.round(x, y, w, h, h / 2, Colors.argb(0.42 * shown, Colors.BLACK));
        if (value > 0) {
            ink.clip(x, y, (float) (w * Math.min(1, value)), h);
            ink.round(x, y, w, h, h / 2, Colors.argb((lit ? 0.3 : 0.17) * shown, Colors.WHITE));
            ink.noClip();
        }
        ink.ring(x, y, w, h, h / 2, line(gui), Colors.argb((lit ? 1 : b.active ? 0.32 : 0.13) * shown, Colors.WHITE));
        ink.show(g, g.scissorStack.peek());
        return true;
    }

    /** Um campo de escrever: só a linha de baixo. */
    public static boolean field(GuiGraphicsExtractor g, AbstractWidget b) {
        if (!on()) return false;
        float gui = Minecraft.getInstance().getWindow().getGuiScale();
        Ink ink = of(b).shape.start();
        float thick = line(gui);
        ink.rect(b.getX() * gui, b.getBottom() * gui - thick, b.getWidth() * gui, thick, Colors.argb(b.isFocused() ? 1 : 0.32, Colors.WHITE));
        ink.show(g, g.scissorStack.peek());
        return true;
    }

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
                Colors.argb((b.active ? b.isHoveredOrFocused() ? 1 : 0.86 : 0.34) * b.getAlpha(), Colors.WHITE));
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
        ink.shaded(type, text, b.getX() * gui + (middle ? (room - wide) / 2 : 0), (b.getY() + b.getHeight() / 2F) * gui + TITLE * gui * 0.12F, Colors.argb(b.getAlpha(), Colors.WHITE));
        ink.show(g, g.scissorStack.peek());
        return true;
    }

    private static Drawn of(AbstractWidget b) { return drawn.computeIfAbsent(b, x -> new Drawn(new Ink(), new Ink())); }

    private static int line(float gui) { return Math.max(1, Math.round(gui * 0.4F)); }

    private static boolean colored(FormattedText message) {
        return message.visit((style, text) -> style.isEmpty() ? Optional.empty() : Optional.of(true), net.minecraft.network.chat.Style.EMPTY).isPresent();
    }
}
