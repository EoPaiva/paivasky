package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import java.util.Set;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Agachar e usar um item de necromancia abre a lista de almas, e um clique ali apaga. O primeiro clique em cada uma só avisa. */
public final class SoulGuard {
    private static final Set<String> ITEMS = Set.of("NECROMANCER_SWORD", "SUMMONING_RING", "REAPER_SCYTHE");
    private static final long OPENING = 2000;
    private static final long AGAIN = 4000;
    private static long used;
    private static AbstractContainerScreen<?> souls;
    private static int asked = -1;
    private static long askedAt;

    private SoulGuard() { }

    public static void register() {
        UseItemCallback.EVENT.register((player, level, hand) -> {
            if (level.isClientSide() && player.isShiftKeyDown() && ITEMS.contains(SkyBlockItem.id(player.getItemInHand(hand)))) used = System.currentTimeMillis();
            return InteractionResult.PASS; // só olha; o clique segue igual
        });
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (screen == souls) return;
            souls = screen instanceof ContainerScreen chest && System.currentTimeMillis() - used < OPENING ? chest : null;
            asked = -1;
        });
    }

    static boolean keeps(AbstractContainerScreen<?> screen, Slot slot) {
        if (screen != souls || !PaivaPack.config().soulGuard || !SkyBlock.active() || slot == null || slot.container instanceof Inventory || !slot.hasItem()) return false;
        String name = Texts.plain(slot.getItem().getHoverName()).strip();
        if (name.isEmpty() || name.equals("Close") || name.equals("Go Back")) return false;
        long now = System.currentTimeMillis();
        if (slot.index == asked && now - askedAt < AGAIN) return false;
        asked = slot.index;
        askedAt = now;
        Alerts.show(t("Apagar esta alma?", "Remove this soul?"), name + t(": clique de novo para apagar", ": click again to remove"), Colors.DANGER, 1);
        return true;
    }
}
