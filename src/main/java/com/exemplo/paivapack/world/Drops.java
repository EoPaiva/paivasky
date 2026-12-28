package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.Profile;
import com.exemplo.paivapack.core.ChatText;
import com.exemplo.paivapack.core.DropLog;
import com.exemplo.paivapack.core.DropText;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.inventory.ItemDrawer;
import com.exemplo.paivapack.inventory.Market;
import com.exemplo.paivapack.inventory.MenuNotes;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Objects;
import org.slf4j.LoggerFactory;

/** Guarda cada drop raro do jogador, com quanto valia, onde foi e o Magic Find. */
public final class Drops {
    /** Um item comum abaixo disto não entra no histórico. */
    private static final double WORTH_KEEPING = 100_000;
    private static DropLog log = new DropLog();
    private static Path folder;
    private static long stamp;

    private Drops() { }

    public static DropLog log() { return log; }

    public static void register(Path saveFolder) {
        folder = saveFolder;
        Profile.onChange(next -> {
            DropLog earlier = Profile.id() == null ? log : new DropLog();
            try {
                log = DropLog.load(file(next));
            } catch (IOException e) {
                LoggerFactory.getLogger("PaivaPack").warn("Não consegui ler os drops guardados", e);
                log = new DropLog();
            }
            log.merge(earlier);
        });
    }

    /** Quanto o drop vale agora; zero se não há preço. */
    static double worth(DropText drop) {
        Prices prices = Market.prices();
        if (drop.pet()) return prices == null ? 0 : prices.of(drop.petKey());
        double worth = prices == null ? 0 : new ChatText.Loot(drop.name(), drop.count(), drop.rarest()).worth(prices);
        return worth > 0 ? worth : drop.count() * MenuNotes.worth(ItemDrawer.id(drop.name()));
    }

    static void note(DropText drop, double worth, long now) { Highlights.drop(keep(drop, worth, now), drop.rarest()); }

    /** Só guarda no histórico, para quem já tem o próprio destaque. */
    static DropLog.Drop keep(DropText drop, double worth, long now) {
        boolean notable = drop.rarest() || drop.pet() || worth >= WORTH_KEEPING;
        // Dois drops iguais podem chegar no mesmo instante, e cada um conta
        now = Math.max(now, stamp + 1);
        stamp = now;
        DropLog.Drop d = new DropLog.Drop();
        d.name = drop.name();
        d.id = drop.pet() ? "" : Objects.requireNonNullElse(ItemDrawer.id(drop.name()), "");
        d.tier = drop.tier();
        d.count = drop.count();
        d.worth = Math.round(worth);
        d.find = drop.find();
        d.place = SkyBlock.area();
        d.when = now;
        if (!PaivaPack.config().dropLog || !notable) return d;
        log.add(d);
        if (Profile.id() == null) return d;
        try {
            log.save(file(Profile.id()));
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui guardar o drop", e);
        }
        return d;
    }

    private static Path file(String profile) { return folder.resolve(profile + "-drops.json"); }
}
