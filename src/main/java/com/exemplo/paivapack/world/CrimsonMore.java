package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Brand;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Coords;
import com.exemplo.paivapack.core.CrimsonText;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

/** Os pedidos do dia, o Vanquisher e o que os NPCs da Crimson Isle querem. */
final class CrimsonMore {
    private static final int GOLD = 0xFFD58A;

    private CrimsonMore() { }

    static void register(Config c) {
        Hud.add(new Panel("pedidos", "Pedidos da facção", "Faction quests", Stack.Side.LEFT, () -> c.crimsonQuests, CrimsonMore::rows, () -> List.of(
                Row.of("Bladesoul", ""), Row.of("Lavahorse", "x3", Colors.READY))));
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !SkyBlock.active()) return;
            String text = Texts.plain(message).strip();
            if (c.vanquisher && Crimson.here() && text.equals("A Vanquisher is spawning nearby!")) {
                BlockPos me = Minecraft.getInstance().player.blockPosition();
                Alerts.show(t("Vanquisher nascendo", "Vanquisher spawning"), Colors.MYTHIC);
                Offer.line("Vanquisher ", t("[Chamar o grupo]", "[Call the party]"), Brand.party(Coords.format(me.getX(), me.getY(), me.getZ()) + " | Vanquisher"));
            }
            CrimsonText.Wish wish = c.crimsonQuests ? CrimsonText.wish(text) : null;
            if (wish != null) Offer.line(wish.who() + t(" quer ", " wants ") + wish.item() + " ", t("[Pegar do sack]", "[Get from sack]"), "gfs " + wish.id() + " 1");
        });
    }

    private static List<Row> rows() {
        if (!Crimson.here()) return List.of();
        List<Row> rows = new ArrayList<>();
        for (CrimsonText.Quest q : CrimsonText.quests(SkyBlock.tab().section("Faction Quests"))) {
            if (!q.done()) rows.add(Row.of(q.name(), q.amount() > 1 ? "x" + q.amount() : "1", GOLD));
        }
        return rows;
    }
}
