package com.exemplo.paivapack.chat;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.Keys;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.world.SkyBlock;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.Optional;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

/** Uma tecla no lugar de abrir o chat e clicar no último botão que apareceu. Um aperto, um comando. */
public final class ChatKey {
    private static final long LIFE = 30_000;
    /** Um botão que acabou de aparecer não sai por engano no aperto do anterior. */
    private static final long FRESH = 400;
    private static final long CONFIRM = 6_000;
    private static String command;
    private static long at;
    private static boolean ours;
    private static long askedAt;

    private ChatKey() { }

    public static void register(KeyMapping.Category category) {
        KeyMapping key = Keys.add("botao", InputConstants.KEY_Y, category);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay && SkyBlock.active()) seen(message, false); });
        SkyBlock.onLeave(() -> command = null);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.consumeClick()) {
                long now = System.currentTimeMillis();
                if (!PaivaPack.config().chatKey || command == null || !KeyCommands.onHypixel() || now - at > LIFE || now - at < FRESH) continue;
                // O botão que não é do mod mostra o comando primeiro; só o segundo aperto manda
                if (!ours && now - askedAt > CONFIRM) {
                    askedAt = now;
                    Alerts.quiet("/" + brief(command) + t("  aperte de novo", "  press again"));
                    continue;
                }
                String send = command;
                command = null; // o mesmo botão nunca sai duas vezes
                Alerts.quiet("/" + brief(send));
                KeyCommands.send(send);
            }
        });
    }

    private static String brief(String text) { return text.length() > 60 ? text.substring(0, 60) + t(" e mais", " and more") : text; }

    /** @param mod se o botão foi escrito pelo próprio PaivaSky e pode sair sem confirmar */
    static void seen(Component message, boolean mod) {
        message.visit((style, text) -> {
            if (style.getClickEvent() instanceof ClickEvent.RunCommand run) {
                command = run.command().replaceFirst("^/", "");
                at = System.currentTimeMillis();
                ours = mod;
                askedAt = 0;
            }
            return Optional.empty();
        }, Style.EMPTY);
    }
}
