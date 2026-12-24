package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Cooldowns;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;

/** Fire Freeze Staff: a hora de usar no Professor, quanto falta para o círculo congelar e quanto dura o gelo. */
final class FireFreeze {
    private static final String ABILITY = "Fire Freeze";
    private static final String WEAKNESS = "[BOSS] The Professor: Oh? You found my Guardians' one weakness?";
    private static final long USE_IN = 5700;
    private static final long CHARGE = 5000;
    private static final long FROZEN = 10_000;
    private static long useAt;
    private static long placed;
    private static boolean told;

    private FireFreeze() { }

    static void register() {
        Hud.add(new Panel("gelo", "Fire Freeze", "Fire Freeze", Stack.Side.RIGHT, () -> PaivaPack.config().fireFreeze, FireFreeze::rows,
                () -> List.of(Row.of(t("Congela em", "Freezes in"), "3.2s", Colors.MOON))));
        SkyBlock.onLeave(() -> useAt = placed = 0);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!PaivaPack.config().fireFreeze || !SkyBlock.active()) return;
            long now = System.currentTimeMillis();
            String text = Texts.plain(message);
            if (!overlay) {
                if (text.strip().equals(WEAKNESS)) useAt = now + USE_IN;
            } else if (ABILITY.equals(Cooldowns.used(text)) && now > placed + CHARGE) {
                // O texto do gasto de mana fica alguns segundos na barra; o círculo é um só
                placed = now;
                told = false;
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            long now = System.currentTimeMillis();
            if (useAt > 0 && now >= useAt) {
                useAt = 0;
                Alerts.show(t("Fire Freeze agora!", "Fire Freeze now!"), Colors.MOON);
            }
            if (placed > 0 && !told && now >= placed + CHARGE) {
                told = true;
                Alerts.show(t("Congelou!", "Frozen!"), Colors.MOON);
            }
            if (placed > 0 && now >= placed + CHARGE + FROZEN) placed = 0;
        });
    }

    private static List<Row> rows() {
        long now = System.currentTimeMillis();
        if (useAt > now) return List.of(Row.of(t("Usar em", "Use in"), seconds(useAt - now), Colors.MOON));
        if (placed == 0) return List.of();
        long charge = placed + CHARGE - now;
        return List.of(charge > 0 ? Row.of(t("Congela em", "Freezes in"), seconds(charge), Colors.MOON)
                : Row.of(t("Congelado por", "Frozen for"), seconds(Math.max(0, charge + FROZEN)), Colors.READY));
    }

    private static String seconds(long millis) { return String.format(Locale.ROOT, "%.1fs", millis / 1000.0); }
}
