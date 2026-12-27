package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.core.CombatText;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.MenuText;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;

/** Quanto falta para o medidor de sorte do slayer garantir o item escolhido. */
public final class SlayerMeter {
    private static final String GOAL = "rng.meta.";
    private static String slayer = "";

    private SlayerMeter() { }

    /** O menu do medidor mostra o item escolhido. */
    public static void goal(String of, String item, long need) {
        String key = GOAL + of + "." + item;
        if (Notes.book().get(key) == need) return;
        for (String old : Notes.book().under(GOAL + of + ".").keySet()) Notes.book().remove(GOAL + of + "." + old);
        Notes.book().set(key, need);
    }

    static void register(Config c) {
        Hud.add(new Panel("medidor", "Medidor do slayer", "Slayer RNG meter", Stack.Side.LEFT, () -> c.rngMeter, SlayerMeter::rows, () -> List.of(
                Row.bar("Judgement Core", "62%", Colors.WHITE, 0.62), Row.of(t("Garantido em", "Guaranteed in"), "214 bosses"))));
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay && (c.rngMeter || c.luckLog) && SkyBlock.active()) message(Texts.plain(message)); });
    }

    private static void message(String text) {
        long stored = MenuText.meter(text);
        if (stored < 0) return;
        String quest = CombatText.quest(SkyBlock.board());
        if (quest != null) slayer = quest.replaceFirst(" [IV]+$", "");
        if (slayer.isEmpty()) return;
        long before = Notes.book().get("rng.agora." + slayer);
        if (stored > before && before > 0) Notes.book().set("rng.cada." + slayer, stored - before);
        Notes.book().set("rng.agora." + slayer, stored);
        LuckKeeper.meter(before, stored);
    }

    private static List<Row> rows() {
        String quest = CombatText.quest(SkyBlock.board());
        if (quest == null) return List.of();
        slayer = quest.replaceFirst(" [IV]+$", "");
        if (!Notes.book().has("rng.agora." + slayer)) return List.of();
        long now = Notes.book().get("rng.agora." + slayer);
        long each = Notes.book().get("rng.cada." + slayer);
        for (Map.Entry<String, Long> e : Notes.book().under(GOAL + slayer + ".").entrySet()) {
            double part = Math.min(1, now / (double) e.getValue());
            List<Row> rows = new ArrayList<>(List.of(Row.bar(e.getKey(), Math.round(part * 100) + "%", part >= 1 ? Colors.READY : Colors.WHITE, part)));
            if (each > 0 && part < 1) rows.add(Row.of(t("Garantido em", "Guaranteed in"), (e.getValue() - now + each - 1) / each + " bosses"));
            return rows;
        }
        return List.of(Row.of("RNG Meter", Prices.format(now)));
    }
}
