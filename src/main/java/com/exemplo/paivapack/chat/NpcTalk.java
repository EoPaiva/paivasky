package com.exemplo.paivapack.chat;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Dialogue;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.GameText;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;

/** Continua sozinho as conversas com NPCs. Shift ou o chat aberto deixam a resposta com o jogador. */
public final class NpcTalk {
    private static final String ASK = "Select an option:";
    /** Tempo de ver a pergunta e apertar Shift. */
    private static final int WAIT = 8;

    /** Um botão do chat: o texto dele e o que o clique faz. */
    record Button(String label, ClickEvent click) {
        /** O mesmo que clicar nele. */
        void press() {
            var player = Minecraft.getInstance().player;
            if (player == null) return;
            if (click instanceof ClickEvent.RunCommand run) KeyCommands.send(run.command());
            else if (click instanceof ClickEvent.Custom custom) player.connection.send(new ServerboundCustomClickActionPacket(custom.id(), custom.payload()));
        }
    }

    private static final Dialogue talk = new Dialogue();
    private static Button next;
    private static int wait;

    private NpcTalk() { }

    public static void register() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !PaivaPack.config().npcTalk || !SkyBlock.active() || !asks(message)) return;
            List<Button> all = buttons(message);
            int pick = talk.answer(all.stream().map(Button::label).toList(), System.currentTimeMillis());
            next = pick < 0 ? null : all.get(pick);
            wait = WAIT;
        });
        // Uma linha embaixo, depois que a resposta chega: a fala original continua no chat
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !PaivaPack.config().translateNpc || !SkyBlock.active()) return;
            String said = GameText.unknownTalk(message);
            if (said == null) return;
            Translator.incoming(said, true, (made, unsure) -> {
                if (made != null && !made.equalsIgnoreCase(said))
                    Minecraft.getInstance().gui.hud.getChat().addClientSystemMessage(Component.literal("  " + made).withColor(Colors.DIM));
            });
        });
        SkyBlock.onLeave(() -> {
            next = null;
            talk.forget();
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (next == null || --wait > 0) return;
            Button now = next;
            next = null;
            if (!PaivaPack.config().npcTalk || !KeyCommands.onHypixel()) return;
            if (mc.gui.screen() instanceof ChatScreen || mc.options.keyShift.isDown()) return;
            mc.gui.hud.getChat().addClientSystemMessage(Component.literal(t("Respondi: ", "Answered: ") + now.label).withColor(Colors.DIM));
            now.press();
        });
    }

    static boolean asks(Component message) { return Texts.plain(message).stripLeading().startsWith(ASK); }

    /** Os botões da mensagem, na ordem. Um botão pode vir em vários pedaços. */
    static List<Button> buttons(Component message) {
        List<Button> all = new ArrayList<>();
        message.visit((style, text) -> {
            ClickEvent click = style.getClickEvent();
            if (!(click instanceof ClickEvent.RunCommand) && !(click instanceof ClickEvent.Custom)) return Optional.empty();
            if (!all.isEmpty() && all.getLast().click.equals(click)) text = all.removeLast().label + text;
            all.add(new Button(text, click));
            return Optional.empty();
        }, Style.EMPTY);
        all.replaceAll(b -> new Button(Texts.plain(Component.literal(b.label)).replaceFirst("^[\\s➜]+", "").strip(), b.click));
        all.removeIf(b -> b.label.isEmpty());
        return all;
    }
}
