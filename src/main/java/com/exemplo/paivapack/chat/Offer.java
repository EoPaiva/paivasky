package com.exemplo.paivapack.chat;

import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/** Linhas que só o jogador vê, algumas com um botão. O comando só sai se ele clicar. */
public final class Offer {
    /** Saem no fim do tick, para ficar embaixo da mensagem que as causou. */
    private static final List<Component> waiting = new ArrayList<>();

    private Offer() { }

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (waiting.isEmpty()) return;
            waiting.forEach(mc.gui.hud.getChat()::addClientSystemMessage);
            waiting.clear();
        });
    }

    public static void say(String text, int color) { waiting.add(Component.literal(text).withColor(color)); }

    public static void line(String text, String button, String command) {
        Style style = Style.EMPTY.withColor(Colors.MOON).withBold(true).withClickEvent(new ClickEvent.RunCommand("/" + command));
        MutableComponent line = Component.literal(text).withColor(Colors.DIM);
        waiting.add(line.append(Component.literal(button).withStyle(style)));
        ChatKey.seen(waiting.getLast(), true);
    }
}
