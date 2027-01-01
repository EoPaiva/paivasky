package com.exemplo.paivapack.chat;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.Keys;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.world.SkyBlock;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;

/** Uma tecla no lugar de abrir o chat e clicar no último botão que apareceu. Um aperto, um comando. */
public final class ChatKey {
    private static final long LIFE = 30_000;
    /** Um botão que acabou de aparecer não sai por engano no aperto do anterior. */
    private static final long FRESH = 400;
    private static final long CONFIRM = 6_000;
    private static final long AGAIN = 2_000;
    private static NpcTalk.Button button;
    private static long at;
    private static boolean ours;
    private static long askedAt;

    /** O que a tecla faz quando não há botão nenhum esperando. */
    private static Supplier<String> otherwise = () -> null;
    private static long otherwiseAt;

    private ChatKey() { }

    /** @param command o comando sem a barra, ou nulo se agora não há o que fazer */
    public static void otherwise(Supplier<String> command) { otherwise = command; }

    private static void alone(long now) {
        String command = otherwise.get();
        if (command == null || now - otherwiseAt < AGAIN) return;
        otherwiseAt = now;
        Alerts.quiet("/" + command);
        KeyCommands.send(command);
    }


    public static void register(KeyMapping.Category category) {
        KeyMapping key = Keys.add("botao", InputConstants.KEY_Y, category);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay && SkyBlock.active() && !ChatHelp.hiding()) seen(message, false); });
        SkyBlock.onLeave(() -> button = null);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.consumeClick()) {
                long now = System.currentTimeMillis();
                if (!PaivaPack.config().chatKey || !KeyCommands.onHypixel()) continue;
                if (button == null || now - at > LIFE) {
                    alone(now);
                    continue;
                }
                if (now - at < FRESH) continue;
                // O botão que não é do mod mostra o comando primeiro; só o segundo aperto manda
                if (!ours && now - askedAt > CONFIRM) {
                    askedAt = now;
                    Alerts.quiet(brief(button) + t("  aperte de novo", "  press again"));
                    continue;
                }
                NpcTalk.Button pressed = button;
                button = null; // o mesmo botão nunca sai duas vezes
                Alerts.quiet(brief(pressed));
                pressed.press();
            }
        });
    }

    /** O comando que vai sair ou, quando o servidor não diz qual é, o texto do botão. */
    private static String brief(NpcTalk.Button b) {
        String text = b.click() instanceof ClickEvent.RunCommand run ? "/" + run.command().replaceFirst("^/", "") : b.label();
        return text.length() > 60 ? text.substring(0, 60) + t(" e mais", " and more") : text;
    }

    /** @param mod se o botão foi escrito pelo próprio PaivaSky e pode sair sem confirmar */
    static void seen(Component message, boolean mod) {
        List<NpcTalk.Button> all = NpcTalk.buttons(message);
        if (all.isEmpty()) return;
        button = NpcTalk.asks(message) ? all.getFirst() : all.getLast(); // em uma pergunta de NPC, continuar é a primeira opção
        at = System.currentTimeMillis();
        ours = mod;
        askedAt = 0;
    }
}
