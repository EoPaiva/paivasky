package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.Profile;
import com.exemplo.paivapack.player.PlayerSource;
import com.exemplo.paivapack.player.PlayerSource.Lookup;
import com.exemplo.paivapack.player.PlayerSource.State;
import java.util.Locale;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;

/** Quanto Soulflow há: do Tab, se ele mostra; senão, do seu próprio perfil. */
public final class Soulflow {
    /** O Tab chega aos poucos depois de trocar de ilha. */
    private static final int WAIT = 10 * 20;
    private static final long AGAIN = 15 * 60_000;
    private static String last;
    private static Lookup asked;
    private static long askedAt = -AGAIN;
    private static int without;

    private Soulflow() { }

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(Soulflow::tick);
        Profile.onChange(p -> {
            last = null;
            asked = null;
            askedAt = -AGAIN;
        });
    }

    private static void tick(Minecraft mc) {
        if (!SkyBlock.active() || !PaivaPack.config().boardSoulflow || mc.player == null) return;
        String tab = SkyBlock.tab().value("Soulflow");
        if (tab != null) {
            last = tab;
            without = 0;
            return;
        }
        if (asked != null && asked.state() != State.LOADING) {
            if (asked.state() == State.READY) last = String.format(Locale.ROOT, "%,d", (long) asked.member().number("stats.miscStats.soulflow"));
            asked = null;
        }
        if (++without < WAIT || asked != null || !PlayerSource.linked()) return;
        long now = System.nanoTime() / 1_000_000;
        if (now - askedAt < AGAIN) return;
        askedAt = now;
        asked = PlayerSource.find(mc.getUser().getName());
    }

    /** O valor do Tab, ou o último conhecido com "~" na frente, porque o perfil demora a mudar. Nulo se ninguém sabe. */
    static String now() {
        String tab = SkyBlock.tab().value("Soulflow");
        return tab != null ? tab : last == null ? null : "~" + last;
    }
}
