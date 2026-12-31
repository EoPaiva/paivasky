package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.CombatText;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.PartyChat;
import com.exemplo.paivapack.core.BossOwners;
import com.exemplo.paivapack.core.Coords;
import com.exemplo.paivapack.paint.Colors;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Entity;

/** Quando o boss do jogador nasce, manda o lugar ao grupo, ou oferece um botão no chat. E marca na tela os bosses dos outros, à vista. */
public final class SlayerBoss {
    private static final String COMMAND = "paivaboss";
    private static final BossOwners owners = new BossOwners();
    private static BlockPos mine;
    private static String quest = "";

    private SlayerBoss() { }

    /** A última missão vista no placar, como "Revenant Horror V". */
    static String lately() { return quest; }

    public static void register() {
        SkyBlock.onLeave(() -> {
            owners.reset();
            mine = null;
        });
        SkyBlock.onRead(() -> {
            Minecraft mc = Minecraft.getInstance();
            String now = CombatText.quest(SkyBlock.board());
            if (now != null) quest = now;
            if (!Activity.slayer.board(SkyBlock.board(), System.currentTimeMillis())) return;
            BlockPos at = mc.player.blockPosition();
            if (PaivaPack.config().bossBornShare && PartyChat.tell(Coords.format(at.getX(), at.getY(), at.getZ()) + " | " + Waypoints.BOSS)) return;
            if (!PaivaPack.config().bossCoords) return;
            mine = at;
            Style button = Style.EMPTY.withColor(Colors.MOON).withBold(true)
                    .withClickEvent(new ClickEvent.RunCommand("/" + COMMAND))
                    .withHoverEvent(new HoverEvent.ShowText(Component.literal(t("Manda uma mensagem no /pc", "Sends one message in /pc"))));
            Offer.add(Component.literal(t("Seu boss nasceu. ", "Your boss spawned. ")).withColor(Colors.DIM)
                    .append(Component.literal(t("[Mandar o lugar ao grupo]", "[Send the place to the party]")).withStyle(button)));
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) ->
                dispatcher.register(ClientCommands.literal(COMMAND).executes(c -> {
                    if (mine == null) {
                        c.getSource().sendError(Component.literal(t("Nenhum boss seu nasceu nesta ilha.", "No boss of yours spawned on this island.")));
                    } else {
                        Waypoints.share(mine, Waypoints.BOSS);
                        mine = null; // um clique, uma mensagem
                    }
                    return 1;
                })));
        Entities.watch(() -> PaivaPack.config().otherBosses, () -> { }, SlayerBoss::markOther);
    }

    private static void markOther(Entity e) {
        String owner = e.hasCustomName() ? BossOwners.owner(Texts.plain(e.getCustomName())) : null;
        Minecraft mc = Minecraft.getInstance();
        if (owner == null || owner.equals(mc.player.getGameProfile().name()) || !mc.player.hasLineOfSight(e)) return;
        Waypoints.boss(owner, e.blockPosition(), owners.seen(owner, System.currentTimeMillis()));
    }
}
