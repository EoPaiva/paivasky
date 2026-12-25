package com.exemplo.paivapack.chat;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Courtesy;
import com.exemplo.paivapack.core.LobbyMemory;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import java.net.URI;
import java.util.Set;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.util.Util;

/** O gg e a gorjeta, só para quem ligou, a recompensa diária e o lobby repetido. */
public final class Manners {
    /** Aqui o servidor é só do jogador ou não faz diferença qual é. */
    private static final Set<String> SAME = Set.of("", "Hub", "Dungeon Hub", "Private Island", "Garden", "Catacombs", "Kuudra", "Mineshaft");
    private static final LobbyMemory lobbies = new LobbyMemory();
    private static Courtesy courtesy = new Courtesy();
    private static String reward;
    private static int ticks;

    private Manners() { }

    static void register() {
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> {
            courtesy = new Courtesy();
            reward = null;
        });
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) ->
                overlay || !PaivaPack.config().autoTip || !courtesy.answer(Texts.plain(message), System.currentTimeMillis()));
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay && KeyCommands.onHypixel()) hear(Texts.plain(message)); });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (++ticks % 20 != 0 || mc.player == null || !PaivaPack.config().autoTip || !KeyCommands.onHypixel()) return;
            boolean busy = SkyBlock.inDungeon() || SkyBlock.area().equals("Kuudra") || mc.gui.screen() instanceof ChatScreen;
            if (courtesy.tip(busy, System.currentTimeMillis())) KeyCommands.send("tipall");
        });
        SkyBlock.onRead(() -> {
            if (!PaivaPack.config().lobbySeen) return;
            String id = LobbyMemory.id(SkyBlock.board());
            if (id == null || SkyBlock.area().isEmpty()) return;
            long ago = lobbies.arrive(id, System.currentTimeMillis());
            if (ago >= 0 && !SAME.contains(SkyBlock.area())) Alerts.quiet(t("Você já esteve neste lobby há ", "You were in this lobby ") + ago / 60_000 + t(" min", " min ago"));
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (String name : new String[] {"recompensa", "dailyreward"}) {
                dispatcher.register(ClientCommands.literal(name).executes(c -> {
                    if (reward == null) Offer.say(t("O Hypixel ainda não mandou o link da recompensa. Ele aparece ao entrar no servidor.", "Hypixel has not sent the reward link yet. It shows up when you join."), Colors.DIM);
                    else Util.getPlatform().openUri(URI.create(reward));
                    return 1;
                }));
            }
        });
    }

    private static void hear(String text) {
        Config c = PaivaPack.config();
        String gg = c.autoGg ? courtesy.cheer(text, PartyChat.inParty(), System.currentTimeMillis()) : null;
        if (gg != null) KeyCommands.send(gg);
        String link = Courtesy.reward(text);
        if (link == null || !c.dailyReward) return;
        reward = link;
        Alerts.show(t("Recompensa diária pronta", "Daily reward ready"), Colors.READY);
        Offer.line(t("Sua recompensa diária chegou. ", "Your daily reward is here. "), t("[Abrir a página]", "[Open the page]"), t("recompensa", "dailyreward"));
    }
}
