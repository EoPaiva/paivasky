package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.paint.Colors;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;

/** Os 5 segundos do Wither Shield, contados a partir do uso. */
final class WitherShield {
    private static final long LASTS = 5000;
    private static long until;

    private WitherShield() { }

    static void register() {
        Hud.add(new Panel("shield", "Wither Shield", "Wither Shield", Stack.Side.LEFT, () -> PaivaPack.config().witherShield, () -> {
            long left = until - System.currentTimeMillis();
            return left <= 0 ? List.of() : List.of(Row.bar("Wither Shield", SlayerHelp.seconds(left), Colors.WHITE, (double) left / LASTS));
        }, () -> List.of(Row.bar("Wither Shield", "3.2", Colors.WHITE, 0.64))));
        UseItemCallback.EVENT.register((player, level, hand) -> {
            long now = System.currentTimeMillis();
            if (PaivaPack.config().witherShield && player == Minecraft.getInstance().player && now >= until && SkyBlock.active()
                    && SkyBlockItem.tag(player.getItemInHand(hand)).getListOrEmpty("ability_scroll").stream()
                    .anyMatch(s -> s.asString().orElse("").equals("WITHER_SHIELD_SCROLL"))) until = now + LASTS;
            return InteractionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (until == 0 || System.currentTimeMillis() < until) return;
            until = 0;
            if (mc.player != null) Waypoints.ding();
        });
    }
}
