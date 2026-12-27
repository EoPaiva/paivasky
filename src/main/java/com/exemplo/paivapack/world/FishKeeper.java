package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Catalog;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.FishTrips;
import com.exemplo.paivapack.core.FishTrips.Money;
import com.exemplo.paivapack.core.FishTrips.Trip;
import com.exemplo.paivapack.core.FishingText;
import com.exemplo.paivapack.core.MineLedger;
import com.exemplo.paivapack.core.Notebook;
import com.exemplo.paivapack.core.PickupLog;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.core.Visits;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.ItemDrawer;
import com.exemplo.paivapack.inventory.Market;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.inventory.Stash;
import com.exemplo.paivapack.inventory.Trade;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Quanto a pesca rende de verdade. Só lê o que o jogo já mostra: a boia, o chat, o inventário e o aviso dos sacks. */
public final class FishKeeper {
    public static final Vault<FishTrips.Book> BOOK = new Vault<>("pesca", FishTrips.Book.class, FishTrips.Book::new);
    private static final int EVERY = 5;
    private static final long SETTLE = 3000;
    /** Com capturas demais sem ver uma isca sair, o custo fica pendente. */
    private static final int BLIND = 5;

    private static final Notebook notes = new Notebook();
    private static FishTrips trips = new FishTrips();
    private static MineLedger ledger = new MineLedger(FishTrips.PAUSE);
    private static Map<String, Integer> baits;
    /** Equipamento só conta quando o jogo anunciou o drop. */
    private static final Map<String, Long> announced = new HashMap<>();
    private static long arrived;
    private static int ticks;
    private static Money money;
    private static long made;
    /** Encerrada com a boia ainda na água: só o próximo arremesso abre outra. */
    private static boolean over;

    private FishKeeper() { }

    static void register() {
        Config c = PaivaPack.config();
        Hud.add(new Panel("pescalucro", "Lucro da pesca", "Fishing profit", Stack.Side.LEFT, () -> c.fishingTrips && c.fishingMoney, FishKeeper::rows, () -> List.of(
                Row.big(t("por hora", "per hour"), "4.8M", Colors.READY), Row.of(t("Margem", "Margin"), "2.4M"), Row.of(t("Iscas", "Baits"), "-410k"),
                Row.of(t("Sem o maior drop", "Without the top drop"), t("1M por hora", "1M per hour")), Row.of(t("Tempo", "Time"), "30:12"))));
        SkyBlock.onLeave(() -> {
            arrived = System.currentTimeMillis();
            baits = null;
        });
        com.exemplo.paivapack.Profile.onChange(p -> {
            pause();
            trips = new FishTrips();
            ledger = new MineLedger(FishTrips.PAUSE);
            baits = null;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (++ticks % EVERY != 0 || !c.fishingTrips || mc.player == null) return;
            long now = System.currentTimeMillis();
            Trip t = FishTrips.open(BOOK.get());
            if (t == null) return;
            if (!SkyBlock.active()) {
                if (t.last != Long.MAX_VALUE) pause();
                return;
            }
            if (t.last == Long.MAX_VALUE || now - t.last > FishTrips.PAUSE) {
                baits = null;
                ledger.rebase();
                return;
            }
            look(mc, now);
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay && c.fishingTrips && SkyBlock.active()) chat(message); });
    }

    private static boolean on() { return PaivaPack.config().fishingTrips; }

    private static void pause() {
        if (FishTrips.open(BOOK.get()) == null) return;
        FishTrips f = trips;
        long now = System.currentTimeMillis();
        BOOK.change(b -> f.pause(b, now));
    }

    // ---- o que a pesca avisa

    private static void place(boolean lava) {
        ItemStack held = Minecraft.getInstance().player.getMainHandItem();
        String id = SkyBlockItem.id(held);
        trips.place(SkyBlock.area(), lava, id.isEmpty() ? "" : id);
    }

    /** A boia tocou a água ou a lava; no chão não é um arremesso. */
    static void cast(boolean lava, long now) {
        if (!on()) return;
        over = false;
        place(lava);
        FishTrips f = trips;
        BOOK.change(b -> f.cast(b, now));
    }

    /** A boia continua lá: o tempo de espera também é pesca. */
    static void waiting(boolean lava, long now) {
        if (!on() || over) return;
        place(lava);
        FishTrips f = trips;
        BOOK.change(b -> f.signal(b, now));
    }

    static void caught(int creatures, long now) {
        if (!on() || over) return;
        FishTrips f = trips;
        BOOK.change(b -> {
            f.caught(b, now);
            f.signal(b, now).creatures += creatures;
        });
    }

    // ---- o que entra e o que sai

    private static boolean bait(String id) {
        if (id.endsWith("_BAIT")) return true;
        Catalog.Entry e = ItemDrawer.catalog() == null ? null : ItemDrawer.catalog().get(id);
        return e != null && "BAIT".equals(e.category());
    }

    private static boolean gear(String id) {
        Catalog.Entry e = ItemDrawer.catalog() == null ? null : ItemDrawer.catalog().get(id);
        return e != null && MineLedger.gear(id, e.category()) && System.currentTimeMillis() - announced.getOrDefault(ItemDrawer.name(id), 0L) > FishTrips.LEAST;
    }

    private static void look(Minecraft mc, long now) {
        if (now - arrived < SETTLE) {
            ledger.rebase();
            baits = null;
            return;
        }
        if (ledger.place().isEmpty()) {
            ledger.write(notes);
            ledger.enter("pesca", now);
        }
        boolean menu = mc.gui.screen() instanceof AbstractContainerScreen<?>;
        Map<String, Integer> items = new HashMap<>();
        Map<String, Integer> bag = new HashMap<>();
        var inventory = mc.player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack item = inventory.getItem(i);
            String id = item.isEmpty() ? null : SkyBlockItem.price(item);
            if (id == null) continue;
            if (bait(id)) bag.merge(id, item.getCount(), Integer::sum);
            else if (!gear(id)) items.merge(id, item.getCount(), Integer::sum);
        }
        ledger.inventory(items, menu, now);
        flush(now);
        Map<String, Integer> was = baits;
        baits = bag;
        if (was == null || was.equals(bag)) return;
        Set<String> all = new HashSet<>(was.keySet());
        all.addAll(bag.keySet());
        FishTrips f = trips;
        for (String id : all) {
            int change = bag.getOrDefault(id, 0) - was.getOrDefault(id, 0);
            if (change != 0) BOOK.change(b -> f.baitMoved(b, id, change, menu, now));
        }
    }

    private static void flush(long now) {
        FishTrips f = trips;
        ledger.drain(notes, (id, n) -> BOOK.change(b -> f.item(b, id, n, now)));
    }

    private static void chat(Component message) {
        long now = System.currentTimeMillis();
        String text = Texts.plain(message).strip();
        FishTrips f = trips;
        if (text.startsWith("[Sacks]")) {
            if (FishTrips.open(BOOK.get()) == null) return;
            for (PickupLog.Line line : MineProfit.sacks(message)) {
                String id = ItemDrawer.id(line.name());
                if (id == null) continue;
                if (bait(id)) BOOK.change(b -> f.baitSack(b, id, line.amount(), now));
                else ledger.sack(id, line.amount(), now);
            }
            flush(now);
            return;
        }
        FishingText.Drop drop = FishingText.rare(text);
        if (drop != null) announced.put(drop.name(), now);
        if (!over && text.contains("CATCH! You caught") || text.startsWith("LOOT SHARE")) BOOK.change(b -> f.chat(b, text, now));
    }

    // ---- quanto rendeu

    /** Os preços do modo escolhido: o mercado ou só o NPC. */
    public static Visits.Rates rates() {
        Visits.Rates market = Trade.at(Market.prices(), Trade.alone());
        if (!PaivaPack.config().fishingNpc) return market;
        return new Visits.Rates() {
            @Override
            public double buy(String id, long n) { return market.buy(id, n); }

            @Override
            public double sell(String id, long n) { return Math.max(0, Market.npc(id)) * n; }
        };
    }

    public static void end() {
        FishTrips f = trips;
        long now = System.currentTimeMillis();
        BOOK.change(b -> f.end(b, now));
        baits = null;
        over = true;
    }

    /** A pescaria aberta, com o que ainda não foi visto marcado como pendente. */
    public static Trip now() {
        Trip t = FishTrips.open(BOOK.get());
        if (t == null || t.legs.isEmpty()) return null;
        FishTrips.Leg leg = t.legs.getLast();
        boolean blind = leg.baits.isEmpty() && leg.catches >= BLIND && Stash.all().keySet().stream().anyMatch(FishKeeper::bait);
        if (leg.unsure != blind) BOOK.change(b -> leg.unsure = blind);
        return t;
    }

    private static List<Row> rows() {
        long time = System.currentTimeMillis();
        Trip open = FishTrips.open(BOOK.get());
        if (open == null || open.last == Long.MAX_VALUE || time - open.last > FishTrips.PAUSE) return List.of();
        if (money == null || time - made > 1000) {
            made = time;
            Trip t = now();
            money = t == null ? null : FishTrips.money(t, rates());
        }
        if (money == null) return List.of();
        List<Row> rows = new ArrayList<>();
        Money m = money;
        double hour = m.hour(m.margin());
        if (Double.isNaN(hour)) rows.add(Row.text(t("Medindo ritmo", "Measuring pace")));
        else rows.add(Row.big(m.partial() ? t("por hora, parcial", "per hour, partial") : t("por hora", "per hour"), SkyTime.number(hour), hour >= 0 ? Colors.READY : Colors.DANGER));
        rows.add(Row.of(t("Margem", "Margin"), SkyTime.number(m.margin()), m.margin() >= 0 ? Colors.WHITE : Colors.DANGER));
        if (m.baits() > 0) rows.add(Row.of(t("Iscas", "Baits"), "-" + SkyTime.number(m.baits())));
        if (!m.best().isEmpty()) rows.add(Row.of(ItemDrawer.name(m.best()), SkyTime.number(m.bestCoins())));
        if (!Double.isNaN(hour) && !m.best().isEmpty()) rows.add(Row.of(t("Sem ele, por hora", "Without it, per hour"), SkyTime.number(m.hour(m.without()))));
        rows.add(Row.of(t("Tempo", "Time"), SkyTime.clock(m.time())));
        return rows;
    }
}
