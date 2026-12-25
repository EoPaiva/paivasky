package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.paint.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/** Avisa uma vez quando não cabe mais nada no inventário. */
public final class FullBag {
    /** Um item que só passa pelo último espaço não conta. */
    private static final long SURE = 1500;
    /** Quem joga com um espaço só não ouve o aviso a cada item. */
    private static final long QUIET = 60_000;
    private static long since;
    private static long told;

    private FullBag() { }

    public static void register() {
        Config c = PaivaPack.config();
        SkyBlock.onRead(() -> read(c, System.currentTimeMillis()));
        SkyBlock.onLeave(() -> since = 0);
    }

    private static void read(Config c, long now) {
        Minecraft mc = Minecraft.getInstance();
        if (!c.fullBag || mc.player == null || SkyBlock.inDungeon() || mc.player.getInventory().getNonEquipmentItems().stream().anyMatch(ItemStack::isEmpty)) {
            since = 0;
            return;
        }
        if (since == 0) since = now;
        if (since < 0 || now - since < SURE || mc.gui.screen() != null) return;
        since = -1; // só volta a contar depois de abrir espaço
        if (now - told < QUIET) return;
        told = now;
        Alerts.show(t("Inventário cheio", "Inventory full"), Colors.DANGER);
    }
}
