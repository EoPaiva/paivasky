package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.Profile;
import com.exemplo.paivapack.core.Fortune;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.SmallText;
import com.exemplo.paivapack.world.Purse;
import com.exemplo.paivapack.world.SkyBlock;

/** Anota de tempos em tempos quanto o jogador tem. */
public final class FortuneWatch {
    private static final long EVERY = 5 * 60_000;
    /** O inventário chega aos poucos. */
    private static final long SETTLE = 15_000;
    private static long due;

    private FortuneWatch() { }

    public static void register() {
        SkyBlock.onRead(() -> {
            if (!PaivaPack.config().fortuneLog || Profile.id() == null || SkyBlock.inDungeon()) return;
            long now = System.currentTimeMillis();
            if (due == 0) due = now + SETTLE;
            if (now < due) return;
            due = now + EVERY;
            look();
        });
        SkyBlock.onLeave(() -> due = 0);
    }

    /** Agora mesmo; a tela pede quando abre. */
    public static void look() {
        Prices prices = Market.prices();
        double purse = SmallText.purse(SkyBlock.board());
        if (prices == null || purse <= 0 || Profile.id() == null) return;
        double items = Stash.all().entrySet().stream().mapToDouble(e -> prices.of(e.getKey()) * e.getValue()).filter(v -> v > 0).sum();
        Fortune.note(Notes.book(), Purse.today(), purse + Goals.bank(), items);
    }
}
