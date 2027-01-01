package com.exemplo.paivapack.chat;

import com.exemplo.paivapack.core.Brand;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/** Linhas que só o jogador vê, algumas com um botão. O comando só sai se ele clicar. */
public final class Offer {
    /** Saem no fim do tick, para ficar embaixo da mensagem que as causou. */
    private static final List<Component> waiting = new ArrayList<>();
    private static final List<Component> returned = new ArrayList<>();

    private Offer() { }

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            // O que é do servidor volta como veio, sem a marca do mod
            for (Component line : returned) mc.gui.hud.getChat().addClientSystemMessage(line);
            returned.clear();
            if (waiting.isEmpty()) return;
            // Linhas que saem juntas são uma mensagem só: a marca vai na primeira e as outras ficam recuadas
            for (int i = 0; i < waiting.size(); i++) mc.gui.hud.getChat().addClientSystemMessage(i == 0 ? marked(waiting.get(i)) : Component.literal("  ").append(waiting.get(i)));
            waiting.clear();
        });
    }

    /** A mensagem com a marca do mod na frente. */
    public static MutableComponent marked(Component line) { return Component.empty().append(Component.literal(Brand.MARK).withColor(0xB794FF)).append(line); }

    /** Uma linha já montada. */
    public static void add(Component line) { waiting.add(line); }

    /** Uma mensagem do servidor que ficou segura e volta para o chat. */
    static void giveBack(Component message) { returned.add(message); }

    public static MutableComponent text(String text, int color) { return Component.literal(text).withColor(color); }

    /** Um texto que explica mais com o mouse em cima. */
    public static MutableComponent noted(String text, int color, Component note) {
        return Component.literal(text).withStyle(Style.EMPTY.withColor(color).withHoverEvent(new HoverEvent.ShowText(note)));
    }

    /** Tira do chat a mensagem que uma nossa já conta melhor. */
    public static void replace(String text) { ((ChatLines) net.minecraft.client.Minecraft.getInstance().gui.hud.getChat()).paivapack$drop(text); }

    /** @param note o que aparece com o mouse em cima; nulo se nada */
    public static MutableComponent button(String text, int color, String command, String note) {
        Style style = Style.EMPTY.withColor(color).withClickEvent(new ClickEvent.RunCommand("/" + command));
        return Component.literal(text).withStyle(note == null ? style : style.withHoverEvent(new HoverEvent.ShowText(Component.literal(note))));
    }

    public static void say(String text, int color) { waiting.add(Component.literal(text).withColor(color)); }

    public static void line(String text, String button, String command) { line(text, button, command, !com.exemplo.paivapack.core.PartyCommands.careful(command)); }

    /** @param quick se a tecla do último botão manda já no primeiro aperto */
    static void line(String text, String button, String command, boolean quick) {
        Style style = Style.EMPTY.withColor(Colors.MOON).withBold(true).withClickEvent(new ClickEvent.RunCommand("/" + command));
        MutableComponent line = Component.literal(text).withColor(Colors.DIM);
        waiting.add(line.append(Component.literal(button).withStyle(style)));
        ChatKey.seen(waiting.getLast(), quick);
    }
}
