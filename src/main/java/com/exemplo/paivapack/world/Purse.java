package com.exemplo.paivapack.world;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Ledger;
import com.exemplo.paivapack.core.SmallText;
import java.time.LocalDate;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;

/** Olha a bolsa no placar e anota no extrato de onde veio cada mudança. */
public final class Purse {
    private static final Ledger ledger = new Ledger();
    private static long pruned;

    private Purse() { }

    public static long today() { return LocalDate.now().toEpochDay(); }

    public static void register() {
        Config c = PaivaPack.config();
        SkyBlock.onRead(() -> {
            if (!c.coinLedger) {
                ledger.leave();
                return;
            }
            long now = System.currentTimeMillis();
            String title = Minecraft.getInstance().gui.screen() instanceof ContainerScreen chest ? Texts.plain(chest.getTitle()) : "";
            ledger.purse(SmallText.purse(SkyBlock.board()), title, now);
            long day = today();
            ledger.settle(Notes.book(), day, now, false);
            if (pruned != day) Ledger.prune(Notes.book(), pruned = day);
        });
        SkyBlock.onLeave(() -> {
            ledger.settle(Notes.book(), today(), System.currentTimeMillis(), true);
            ledger.leave();
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay && c.coinLedger && SkyBlock.active()) ledger.message(Texts.plain(message), System.currentTimeMillis());
        });
    }
}
