package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Catalog;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.MineLedger;
import com.exemplo.paivapack.core.MiningText;
import com.exemplo.paivapack.core.Notebook;
import com.exemplo.paivapack.core.PickupLog;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.ItemDrawer;
import com.exemplo.paivapack.inventory.Market;
import com.exemplo.paivapack.inventory.MenuNotes;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.world.item.ItemStack;

/** Quanto a mineração está rendendo, em todas as minas. Só lê o que o jogo já mostra: inventário, aviso dos sacks, chat e Tab. */
public final class MineProfit {
    /** Os lugares e o nome de cada um, em português e inglês. */
    private static final Map<String, String> AREAS = Map.of("Dwarven Mines", "dwarven", "Crystal Hollows", "hollows", "Mineshaft", "shaft",
            "Golemforge", "gold", "Deep Caverns", "deep");
    private static final int EVERY = 5;
    private static final int LISTED = 5;
    /** Ao chegar em um lugar o inventário ainda está sendo enviado. */
    private static final long SETTLE = 3000;
    /** Depois disto sem ganhar nada, o painel sai da tela. */
    private static final long GONE = 300_000;
    private static final MineLedger ledger = new MineLedger();
    private static final Notebook session = new Notebook();
    private static List<Row> rows = List.of();
    private static long counted;
    private static long arrived;
    private static long lastGain;
    private static int ticks;

    private MineProfit() { }

    public static Notebook session() { return session; }

    public static MineLedger ledger() { return ledger; }

    static void register(Config c) {
        Hud.add(new Panel("lucromina", "Lucro da mineração", "Mining profit", Stack.Side.RIGHT, () -> c.mineProfit, MineProfit::rows, () -> List.of(
                Row.big(t("por hora", "per hour"), "14.2M", Colors.READY), Row.of(t("Total", "Total"), "6.8M"), Row.of(t("Tempo", "Time"), "28:40"),
                Row.of("Fine Ruby Gemstone  41", "2.4M"), Row.of("Titanium  310", "1.1M"), Row.of(t("Pó Gemstone por hora", "Gemstone Powder per hour"), "96k"))));
        SkyBlock.onLeave(() -> {
            ledger.leave(System.currentTimeMillis());
            arrived = System.currentTimeMillis();
        });
        SkyBlock.onRead(() -> { if (c.mineProfit) read(); });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (++ticks % EVERY != 0 || !c.mineProfit || ledger.place().isEmpty() || mc.player == null) return;
            long now = System.currentTimeMillis();
            if (now - arrived < SETTLE) ledger.rebase();
            else ledger.inventory(inventory(mc), mc.gui.screen() instanceof AbstractContainerScreen<?>, now);
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay && c.mineProfit && SkyBlock.active()) chat(message); });
    }

    /** Uma conta nova a partir de agora. O total do perfil continua. */
    public static void restart() {
        MineLedger.clear(session);
        ledger.restart();
        counted = 0;
    }

    public static String name(String place) {
        return switch (place) {
            case "dwarven" -> "Dwarven Mines";
            case "glacite" -> "Glacite Tunnels";
            case "hollows" -> "Crystal Hollows";
            case "shaft" -> "Glacite Mineshaft";
            case "gold" -> "Golemforge";
            case "deep" -> "Deep Caverns";
            default -> t("Tudo", "All");
        };
    }

    public static String counted(String what) {
        return switch (what) {
            case "commission" -> t("Comissões", "Commissions");
            case "chest" -> t("Baús de tesouro", "Treasure chests");
            case "corpse" -> t("Corpos", "Corpses");
            case "nucleus" -> "Crystal Nucleus";
            case "portal" -> t("Portais do Mineshaft", "Mineshaft portals");
            case "goblin" -> t("Goblins raros", "Rare goblins");
            default -> what;
        };
    }

    /** O preço de um item no modo escolhido: na hora, por ordem de venda, ou no NPC quando ele paga mais. */
    public static double price(String id) {
        Prices now = Market.prices();
        double fast = MenuNotes.worth(id);
        return now != null && PaivaPack.config().mineOrders && now.bazaar(id) ? Math.max(fast, now.buy(id)) : fast;
    }

    /** Armadura, arma, ferramenta e acessório: trocar de loadout não é lucro. */
    private static boolean gear(String id) {
        Catalog items = ItemDrawer.catalog();
        Catalog.Entry e = items == null ? null : items.get(id);
        return e != null && MineLedger.gear(id, e.category());
    }

    /** A conta de um caderno. @param place um lugar, ou vazio para todos */
    public static MineLedger.Report report(Notebook book, String place) { return MineLedger.report(book, place, MineProfit::price, MineProfit::gear); }

    // ---- leitura

    /** Em que lugar de mineração a pessoa está, ou vazio. */
    static String place() {
        String place = AREAS.getOrDefault(SkyBlock.area(), "");
        return place.equals("dwarven") && MiningMore.glacite() ? "glacite" : place;
    }

    private static void read() {
        long now = System.currentTimeMillis();
        String place = place();
        if (place.isEmpty()) {
            ledger.leave(now);
            return;
        }
        ledger.write(session, Notes.book()); // o caderno muda quando o perfil muda
        if (ledger.place().isEmpty()) lastGain = now; // ao chegar o painel aparece, mesmo sem ganho ainda
        ledger.enter(place, now);
        ledger.powder(SkyBlock.tab().powder(), now);
    }

    /** Tudo o que o jogador carrega e que pode ter sido minerado, pelo código do item. */
    private static Map<String, Integer> inventory(Minecraft mc) {
        Map<String, Integer> all = new HashMap<>();
        var inventory = mc.player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack item = inventory.getItem(i);
            String id = item.isEmpty() ? null : SkyBlockItem.price(item);
            if (id != null && !gear(id)) all.merge(id, item.getCount(), Integer::sum);
        }
        return all;
    }

    private static void chat(Component message) {
        long now = System.currentTimeMillis();
        String text = Texts.plain(message);
        if (text.startsWith("[Sacks]")) {
            for (PickupLog.Line line : sacks(message)) {
                String id = ItemDrawer.id(line.name());
                if (id != null) ledger.sack(id, line.amount(), now);
            }
            return;
        }
        String what = MiningText.counted(text);
        if (what != null) ledger.count(what, 1, now);
    }

    /** O aviso dos sacks: o que entrou e o que saiu ficam em dois textos escondidos na mesma mensagem. */
    public static List<PickupLog.Line> sacks(Component message) {
        List<String> read = new ArrayList<>();
        List<PickupLog.Line> all = new ArrayList<>();
        for (Component part : message.toFlatList()) {
            if (!(part.getStyle().getHoverEvent() instanceof HoverEvent.ShowText hover)) continue;
            String text = Texts.plain(hover.value());
            if (read.contains(text)) continue; // o mesmo texto aparece em cada pedaço colorido
            read.add(text);
            all.addAll(PickupLog.sack(text));
        }
        return all;
    }

    // ---- painel

    private static List<Row> rows() {
        long now = System.currentTimeMillis();
        if (!ledger.idle(now)) lastGain = now;
        if (ledger.place().isEmpty() || now - lastGain > GONE) return List.of();
        if (now - counted < 1000) return rows;
        counted = now;
        MineLedger.Report all = report(session, "");
        long running = ledger.running(now);
        List<Row> fresh = new ArrayList<>();
        double rate = all.perHour(all.coins(), running);
        if (rate > 0) fresh.add(Row.big(t("por hora", "per hour"), SkyTime.number(rate), Colors.READY));
        if (all.coins() != 0) fresh.add(Row.of(t("Total", "Total"), SkyTime.number(all.coins()), all.coins() < 0 ? Colors.DANGER : Colors.WHITE));
        fresh.add(Row.of(t("Tempo", "Time"), SkyTime.clock(all.time() + running)));
        for (MineLedger.Line l : all.lines().subList(0, Math.min(LISTED, all.lines().size()))) {
            fresh.add(Row.of(ItemDrawer.name(l.id()) + "  " + SkyTime.number(l.amount()), l.coins() > 0 ? SkyTime.number(l.coins()) : ""));
        }
        if (all.spent() > 0) fresh.add(Row.of(t("Chaves usadas", "Keys used"), "-" + SkyTime.number(all.spent()), Colors.DANGER));
        all.powder().forEach((kind, n) -> {
            double each = all.perHour(n, running);
            if (each > 0) fresh.add(Row.of(t("Pó " + kind + " por hora", kind + " Powder per hour"), SkyTime.number(each)));
        });
        all.counts().forEach((what, n) -> fresh.add(Row.of(counted(what), "" + n)));
        if (all.lines().isEmpty()) fresh.add(Row.text(t("Comece a minerar", "Start mining")));
        rows = fresh;
        return rows;
    }
}
