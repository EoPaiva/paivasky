package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.DeathLog;
import com.exemplo.paivapack.core.DeathLog.Death;
import com.exemplo.paivapack.core.DeathLog.Hit;
import com.exemplo.paivapack.core.Legacy;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.RoomBook;
import com.exemplo.paivapack.core.StatusText;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;

/** Como o jogador morreu: a vida dele nos últimos segundos, o maior golpe e o que estava em recarga. */
public final class Deaths {
    private static final DeathLog log = new DeathLog();

    private Deaths() { }

    public static List<Death> all() { return log.deaths(); }

    static void register() {
        // ALLOW vem antes de os medidores tirarem a vida do texto da barra
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            boolean recap = PaivaPack.config().deathRecap;
            if (!(recap || PaivaPack.config().dangerRooms) || !SkyBlock.active()) return true;
            long now = System.currentTimeMillis();
            if (overlay) {
                StatusText.Vitals v = StatusText.vitals(Legacy.signs(Texts.plain(message)), null);
                if (v != null) log.see(now, v.health(), v.maxHealth());
                return true;
            }
            String how = DeathLog.how(Texts.plain(message));
            if (how == null) return true;
            DangerWatch.died(DeathLog.killer(how));
            if (!recap) return true;
            var room = SkyBlock.inDungeon() ? DungeonRooms.here() : null;
            String place = room == null ? SkyBlock.area() : Dungeon.run.inBoss() ? "Boss" : RoomBook.name(room.name());
            Death death = log.die(now, how, place == null ? "" : place, SecondLives.waiting(now));
            // Sem a vida nos dados não há o que contar além do que o jogo já disse
            if (death.points().size() > 2) Offer.line(story(death) + " ", t("[Ver]", "[See]"), "morte");
            return true;
        });
        SkyBlock.onLeave(log::forget);
    }

    /** "Necron: 20k de vida em 2.4 s. Maior golpe: 12k. Em recarga: Bonzo's Mask 1:12." */
    private static String story(Death d) {
        StringBuilder text = new StringBuilder(cause(d));
        if (d.took() >= 0) text.append(": ").append(Prices.format(d.most())).append(lost(d));
        Hit most = d.biggest();
        if (most != null) text.append(t(". Maior golpe: ", ". Biggest hit: ")).append(Prices.format(most.damage()));
        if (!d.saves().isEmpty()) text.append(t(". Em recarga: ", ". On cooldown: ")).append(String.join(", ", d.saves()));
        return text.append('.').toString();
    }

    /** " de vida em 2.4 s", ou " de vida de uma vez". */
    public static String lost(Death d) { return d.took() < 100 ? t(" de vida de uma vez", " health at once") : t(" de vida em ", " health in ") + seconds(d.took()); }

    public static String cause(Death d) {
        if (!d.by().isEmpty()) return d.by();
        return d.how().contains("void") ? t("Queda no vazio", "Fell into the void") : d.how().startsWith("fell") ? t("Queda", "Fall") : t("Morte", "Death");
    }

    public static String seconds(long time) { return String.format(Locale.ROOT, "%.1f s", time / 1000.0); }
}
