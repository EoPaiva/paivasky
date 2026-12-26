package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.chat.PartyChat;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.ShaftCall;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.paint.Colors;
import java.util.List;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Conta ao grupo onde o portal do Mineshaft apareceu, e leva até o portal de quem avisou. */
public final class ShaftRoute {
    private static final double ARRIVED = 5;
    private static BlockPos portal;
    private static String owner = "";
    private static long until;

    private ShaftRoute() { }

    static void register(Config c) {
        // Quem veio de outra ilha ainda chega a tempo: só o relógio e a chegada apagam o portal
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !SkyBlock.active()) return;
            String text = Texts.plain(message);
            if (text.strip().startsWith("WOW! You found a Glacite Mineshaft portal!")) found(c);
            else if (c.shaftRoute) heard(text);
        });
    }

    private static void found(Config c) {
        if (!c.shaftShare) return;
        BlockPos at = Minecraft.getInstance().player.blockPosition();
        if (PartyChat.tell(ShaftCall.text(MineRoute.map(), at.getX(), at.getY(), at.getZ())) && PartyChat.inParty() && PartyChat.mayLead()) {
            Offer.line(t("O grupo foi avisado do portal. ", "The party knows about the portal. "), t("[Trazer o grupo]", "[Warp the party]"), "p warp");
        }
    }

    private static void heard(String text) {
        Minecraft mc = Minecraft.getInstance();
        var connection = mc.getConnection();
        ShaftCall.Call call = ShaftCall.read(text, name -> connection != null && connection.getPlayerInfo(name) != null, mc.getUser().getName());
        if (call == null) return;
        portal = new BlockPos(call.at().x(), call.at().y(), call.at().z());
        owner = call.who();
        until = System.currentTimeMillis() + ShaftCall.OPEN;
        Alerts.show(t("Mineshaft de ", "Mineshaft from ") + owner, t("O portal fecha em 30 segundos", "The portal closes in 30 seconds"), Colors.READY, 1.4F);
        if (!SkyBlock.area().equals("Dwarven Mines")) Offer.line(t("O portal é nos túneis de gelo. ", "The portal is in the Glacite Tunnels. "), t("[Ir para a base]", "[Go to base]"), "warp base");
    }

    /** O portal aberto para onde ir, ou nulo. */
    static BlockPos portal() {
        if (portal == null) return null;
        Minecraft mc = Minecraft.getInstance();
        if (System.currentTimeMillis() > until || !PaivaPack.config().shaftRoute
                || SkyBlock.area().equals("Mineshaft") || mc.player != null && SkyBlock.area().equals("Dwarven Mines") && mc.player.position().closerThan(Vec3.atCenterOf(portal), ARRIVED)) portal = null;
        return portal;
    }

    static MineEventWatch.Goal goal() {
        BlockPos at = portal();
        return at == null ? null : new MineEventWatch.Goal(ShaftCall.NAME, MineRoute.map().around(at.getX(), at.getY(), at.getZ()), owner, false);
    }

    static String label() { return t("Mineshaft de ", "Mineshaft from ") + owner + "  " + Math.max(0, (until - System.currentTimeMillis()) / 1000) + "s"; }

    static List<Vec3> end() { return portal == null ? List.of() : List.of(Vec3.atBottomCenterOf(portal).add(0, 0.15, 0)); }
}
