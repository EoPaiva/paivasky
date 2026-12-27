package com.exemplo.paivapack.world;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Ledger;
import com.exemplo.paivapack.core.PlayTime;
import com.exemplo.paivapack.core.SmallText;
import java.time.LocalDate;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;

/** Olha a bolsa no placar e anota no extrato de onde veio cada mudança; conta também o tempo de jogo. */
public final class Purse {
    private static final Ledger ledger = new Ledger();
    private static final PlayTime time = new PlayTime();
    private static long pruned;

    private Purse() { }

    public static long today() { return LocalDate.now().toEpochDay(); }

    private static final com.exemplo.paivapack.core.SteadyPurse steady = new com.exemplo.paivapack.core.SteadyPurse();

    /** As moedas na bolsa, ou -1 enquanto o placar não diz ou pode estar só chegando. Zero é bolsa vazia mesmo. */
    public static double coins() { return steady.see(SmallText.purse(SkyBlock.board()), System.currentTimeMillis()); }

    public static void register() {
        Config c = PaivaPack.config();
        SkyBlock.onRead(() -> {
            long now = System.currentTimeMillis();
            long day = today();
            coins();
            if (c.monthRecap) time.seen(Notes.book(), day, now);
            else time.leave();
            if (pruned != day) {
                pruned = day;
                Ledger.prune(Notes.book(), day);
                PlayTime.prune(Notes.book(), day);
            }
            if (!c.coinLedger) {
                ledger.leave();
                return;
            }
            String title = Minecraft.getInstance().gui.screen() instanceof ContainerScreen chest ? Texts.plain(chest.getTitle()) : "";
            ledger.purse(SmallText.purse(SkyBlock.board()), title, now);
            ledger.settle(Notes.book(), day, now, false);
        });
        SkyBlock.onLeave(() -> {
            steady.leave();
            ledger.settle(Notes.book(), today(), System.currentTimeMillis(), true);
            ledger.leave();
            time.leave();
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay && c.coinLedger && SkyBlock.active()) ledger.message(Texts.plain(message), System.currentTimeMillis());
        });
    }
}
