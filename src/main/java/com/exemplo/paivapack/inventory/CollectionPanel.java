package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Collecting;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Notebook;
import com.exemplo.paivapack.core.PickupLog;
import com.exemplo.paivapack.core.Recipes;
import com.exemplo.paivapack.core.Roman;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.MineProfit;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** O painel da coleção que o jogador está juntando agora. O número certo vem do menu; entre uma visita e outra, dos sacks. */
public final class CollectionPanel {
    private static final Pattern MENU = Pattern.compile("(?!Boss ).+ Collections");
    private static final Pattern LEVEL = Pattern.compile(" [IVXL]+$");
    private static Collecting all;
    private static Notebook book;

    private CollectionPanel() { }

    public static void register() {
        Config c = PaivaPack.config();
        Hud.add(new Panel("colecao", "Coleção", "Collection", Stack.Side.RIGHT, () -> c.collectionPanel, CollectionPanel::rows, () -> List.of(
                Row.bar("Cobblestone 9", t("faltam ", "") + "6.4k" + t("", " left"), Colors.WHITE, 0.87), Row.of(t("Por hora", "Per hour"), "58k"), Row.of(t("Sobe em", "Levels up in"), "7 min", Colors.READY))));
        SlotMarks.add(title -> c.collectionPanel && MENU.matcher(title).matches() ? slots -> {
            learn(slots);
            return List.of();
        } : null);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !c.collectionPanel || !SkyBlock.active() || !Texts.plain(message).startsWith("[Sacks]")) return;
            for (PickupLog.Line line : MineProfit.sacks(message)) {
                String id = ItemDrawer.id(line.name());
                if (id != null) all().sack(book, id, line.amount(), System.currentTimeMillis());
            }
        });
    }

    private static Collecting all() {
        if (all == null) all = new Collecting(Recipes.all());
        if (book != Notes.book()) { // outro perfil, outras coleções
            book = Notes.book();
            all.clear();
        }
        return all;
    }

    private static void learn(List<Slot> slots) {
        for (Slot s : slots) {
            if (s.container instanceof Inventory || !s.hasItem()) continue;
            List<String> lore = SkyBlockItem.lore(s.getItem());
            if (lore.stream().noneMatch(l -> l.strip().equals("Click to view!"))) continue;
            String id = ItemDrawer.id(LEVEL.matcher(Texts.plain(s.getItem().getHoverName()).strip()).replaceFirst(""));
            if (id != null) Collecting.learn(Notes.book(), id, lore);
        }
    }

    private static List<Row> rows() {
        Collecting.Now n = all().now(book, System.currentTimeMillis());
        if (n == null) return List.of();
        List<Row> rows = new ArrayList<>();
        String name = ItemDrawer.name(n.id()) + " " + (Roman.write(n.level()));
        if (n.left() == 0) {
            rows.add(Row.bar(name, t("chegou", "reached"), Colors.READY, 1));
            rows.add(Row.text(t("Abra /collections para ver o próximo", "Open /collections to see the next one")));
            return rows;
        }
        rows.add(Row.bar(name, t("faltam ", "") + SkyTime.number(n.left()) + t("", " left"), Colors.WHITE, (double) n.have() / n.need()));
        if (n.hourly() > 0) {
            rows.add(Row.of(t("Por hora", "Per hour"), SkyTime.number(n.hourly())));
            rows.add(Row.of(t("Sobe em", "Levels up in"), SkyTime.span(n.time()), Colors.READY));
        }
        return rows;
    }
}
