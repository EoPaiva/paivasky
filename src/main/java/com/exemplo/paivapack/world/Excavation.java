package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.LootText;
import com.exemplo.paivapack.core.Rate;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.MenuNotes;
import com.exemplo.paivapack.paint.Colors;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;

/** Quanto rende escavar fósseis: o que saiu menos o preço do Suspicious Scrap de cada vez. */
final class Excavation {
    private static final Rate digs = new Rate(600_000);
    private static final Map<String, Integer> items = new LinkedHashMap<>();
    private static double coins;
    private static double spent;

    private Excavation() { }

    static void register(Config c) {
        Hud.add(new Panel("escavacao", "Escavação de fósseis", "Fossil excavation", Stack.Side.RIGHT, () -> c.excavationProfit, Excavation::rows, () -> List.of(
                Row.of(t("Escavações", "Digs"), "24"), Row.of(t("Lucro por vez", "Profit per dig"), "310k", Colors.READY), Row.of("Tusk Fossil", "3"))));
    }

    static void add(LootText.Loot got) {
        digs.add(1, System.currentTimeMillis());
        spent += MenuNotes.worth("SUSPICIOUS_SCRAP");
        got.items().forEach((name, count) -> {
            items.merge(name, count, Integer::sum);
            coins += MenuNotes.named(name) * count;
        });
    }

    private static List<Row> rows() {
        long now = System.currentTimeMillis();
        if (digs.idle(now)) return List.of();
        List<Row> rows = new ArrayList<>(List.of(Row.of(t("Escavações", "Digs"), "" + (int) digs.total())));
        double each = (coins - spent) / Math.max(1, digs.total());
        if (coins > 0) rows.add(Row.of(t("Lucro por vez", "Profit per dig"), SkyTime.number(each), each < 0 ? Colors.DANGER : Colors.READY));
        items.entrySet().stream().sorted(java.util.Comparator.comparingDouble((Map.Entry<String, Integer> e) -> -MenuNotes.named(e.getKey()) * e.getValue())).limit(5)
                .forEach(e -> rows.add(Row.of(e.getKey(), SkyTime.number(e.getValue()))));
        return rows;
    }
}
