package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.Keys;
import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.BazaarOrders;
import com.exemplo.paivapack.core.BazaarOrders.Order;
import com.exemplo.paivapack.core.BazaarOrders.Standing;
import com.exemplo.paivapack.core.BazaarOrders.What;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.FlipLog;
import com.exemplo.paivapack.core.Flips;
import com.exemplo.paivapack.core.Flips.Flip;
import com.exemplo.paivapack.core.Flips.Kind;
import com.exemplo.paivapack.core.Improve;
import com.exemplo.paivapack.core.Notebook;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Rate;
import com.exemplo.paivapack.core.RawCost;
import com.exemplo.paivapack.core.Recipes;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.SmallText;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.Purse;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.slf4j.LoggerFactory;

/** O flipper: o que comprar para revender, as ordens abertas e o lucro de verdade. Mostra e avisa; comprar e vender é sempre o jogador. */
public final class Flipper {
    /** @param stale os preços ou as escolhas mudaram e a conta nova ainda não chegou */
    public record Found(List<Flip> flips, boolean stale) { }

    private record Asked(Kind kind, Prices prices, Flips.Want want) { }

    public static final int GOLD = 0xFFD58A;
    public static final String ORDERS = "managebazaarorders";
    private static final double[] TURNS = {1 / 6.0, 1, 8};
    private static final Pattern MENU = Pattern.compile("(?:Co-op|Your) Bazaar Orders");
    private static final Pattern TAX = Pattern.compile("Current tax: ([\\d.]+)%");
    private static final int PRODUCT = 13;

    private static final BazaarOrders orders = new BazaarOrders();
    private static final Map<Order, Standing> told = new HashMap<>();
    private static final Rate session = new Rate(20 * 60_000);
    private static Notebook book;
    private static Prices checked;
    private static int ticks;

    private static volatile Asked asked;
    private static volatile Asked done;
    private static volatile List<Flip> flips = List.of();
    private static final AtomicBoolean busy = new AtomicBoolean();
    private static Map<String, List<Recipes.Way>> bench;

    private static Flip plan;
    private static String product;
    private static KeyMapping key;

    private Flipper() { }

    public static void register(KeyMapping.Category category, Runnable open) {
        Config c = PaivaPack.config();
        key = Keys.add("flip", InputConstants.UNKNOWN.getValue(), category);
        Hud.add(new Panel("ordens", "Ordens do Bazar", "Bazaar orders", Stack.Side.RIGHT, () -> c.orderWatch, Flipper::rows, Flipper::sample));
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (String name : new String[] {"flip", "flips", "flipper"}) {
                dispatcher.register(ClientCommands.literal(name).requires(x -> c.bazaarFlip).executes(x -> {
                    open.run();
                    return 1;
                }));
            }
        });
        SlotMarks.add(title -> title.contains("➜") || title.startsWith("Bazaar") ? slots -> {
            product(slots);
            return List.of();
        } : null);
        SlotMarks.add(title -> MENU.matcher(title).matches() ? slots -> {
            menu(slots);
            return List.of();
        } : null);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !SkyBlock.active()) return;
            String line = Texts.plain(message).strip();
            if (line.startsWith("[Bazaar] ")) heard(line);
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.consumeClick()) if (c.bazaarFlip && KeyCommands.onHypixel()) open.run();
            if (++ticks % 20 != 0 || !SkyBlock.active()) return;
            Notebook now = Notes.book();
            if (now != book) { // outro perfil, outras ordens
                book = now;
                orders.load(book);
                told.clear();
            }
            if (c.orderWatch && !orders.all().isEmpty()) {
                Market.hurry();
                watch();
            }
            orders.save(book);
        });
    }

    static boolean opens(net.minecraft.client.input.KeyEvent event) { return PaivaPack.config().bazaarFlip && key.matches(event); }

    // ---- o que rende ----

    /** Quanto há para gastar: o que o jogador escolheu, ou a bolsa. */
    public static double budget() {
        double chosen = PaivaPack.config().flipBudget;
        return chosen > 0 ? chosen : purse();
    }

    public static double purse() { return Math.max(0, SmallText.purse(SkyBlock.board())); }

    /** A melhor lista que há agora; a conta roda fora da linha principal do jogo. Nulo se os preços ainda não chegaram. */
    public static Found find(Kind kind) {
        Config c = PaivaPack.config();
        Market.hurry();
        Prices prices = Market.prices();
        if (prices == null) return null;
        Asked now = new Asked(kind, prices, new Flips.Want(budget(), TURNS[Math.clamp(c.flipTurn, 0, 2)], c.bazaarTax, c.flipFast));
        asked = now;
        Asked last = done;
        if (!now.equals(last) && busy.compareAndSet(false, true)) Thread.ofVirtual().name("PaivaPack flips").start(Flipper::count);
        boolean same = last != null && last.kind == kind;
        return new Found(same ? flips : List.of(), !now.equals(last));
    }

    private static void count() {
        try {
            Asked now = asked;
            if (bench == null) {
                Map<String, List<Recipes.Way>> all = new HashMap<>();
                Recipes.all().forEach((id, ways) -> {
                    List<Recipes.Way> kept = ways.stream().filter(w -> w.kind() == 'C').toList();
                    if (!kept.isEmpty()) all.put(id, kept);
                });
                bench = all; // a forja demora e a loja tem limite por dia: cada uma tem a sua lista
            }
            RawCost raw = now.kind == Kind.CRAFT ? new RawCost(bench, now.want.fast() ? now.prices : now.prices.patient()) : null;
            flips = Flips.find(now.kind, now.prices, raw, now.kind == Kind.SHOP ? Recipes.all() : bench, Market::npc, now.want);
            done = now;
        } catch (RuntimeException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui calcular os flips", e);
            flips = List.of();
            done = asked;
        } finally {
            busy.set(false);
        }
    }

    // ---- o flip escolhido ----

    /** Abre o item no Bazar e guarda os números para as placas. */
    public static void start(Flip flip, String id) {
        plan = flip;
        product = id;
        if (flip.each() > 0) FlipLog.promise(Notes.book(), flip.id(), flip.each(), Purse.today());
        go(id);
    }

    public static void go(String id) {
        Prices prices = Market.prices();
        if (prices != null) KeyCommands.send(Improve.market(prices, id, ItemDrawer.name(id)));
    }

    public static Flip plan() { return plan; }

    /** O item do Bazar que está aberto, ou nulo. */
    public static String product() { return product; }

    /** Quanto pedir na placa de quantidade; zero se o item aberto não é o do flip. */
    public static long planned() {
        if (plan == null || product == null) return 0;
        for (Flips.Part p : plan.parts()) if (p.id().equals(product)) return Math.min(71_680, (long) Math.ceil(p.amount() * plan.amount()));
        return product.equals(plan.id()) ? plan.amount() : 0;
    }

    private static boolean mine(Slot s) { return s.container instanceof Inventory; }

    private static void product(List<Slot> slots) {
        Prices prices = Market.prices();
        if (slots.size() <= PRODUCT || prices == null) return;
        boolean page = false;
        for (Slot s : slots) {
            if (mine(s) || !s.hasItem()) continue;
            String name = Texts.plain(s.getItem().getHoverName()).strip();
            page |= name.equals("Create Buy Order");
            if (name.equals("Create Sell Offer") || name.equals("Sell Instantly")) for (String line : SkyBlockItem.lore(s.getItem())) tax(line);
        }
        if (!page) return;
        String id = SkyBlockItem.menuKey(slots.get(PRODUCT).getItem());
        if (id != null && prices.bazaar(id)) product = id;
    }

    private static void tax(String line) {
        Matcher m = TAX.matcher(line.strip());
        double part = m.matches() ? Math.round(Digits.real(m.group(1)) * 1000) / 100_000.0 : 0;
        Config c = PaivaPack.config();
        if (part <= 0 || part > 0.1 || part == c.bazaarTax) return;
        c.bazaarTax = part;
        c.save();
    }

    // ---- as ordens ----

    public static List<Order> orders() { return orders.all(); }

    public static Standing standing(Order o) {
        Prices prices = Market.prices();
        return prices == null ? Standing.NEWER : BazaarOrders.standing(o, prices, Market.at());
    }

    public static double hours(Order o) {
        Prices prices = Market.prices();
        return prices == null ? Double.POSITIVE_INFINITY : BazaarOrders.hours(o, prices);
    }

    /** Lucro por hora desde que o jogo abriu, só do que foi comprado para revender. */
    public static double perHour() { return session.steady(System.currentTimeMillis()); }

    public static double session() { return session.total(); }

    private static void menu(List<Slot> slots) {
        List<Order> seen = new ArrayList<>();
        boolean loaded = false;
        long now = System.currentTimeMillis();
        for (Slot s : slots) {
            if (mine(s) || !s.hasItem()) continue;
            String name = Texts.plain(s.getItem().getHoverName()).strip();
            loaded |= name.equals("Go Back") || name.equals("Close");
            if (!name.startsWith("BUY ") && !name.startsWith("SELL ")) continue;
            String key = SkyBlockItem.menuKey(s.getItem());
            if (key == null) key = ItemDrawer.id(name.substring(name.indexOf(' ') + 1));
            Order o = BazaarOrders.read(key, name, SkyBlockItem.lore(s.getItem()), now);
            if (o != null) seen.add(o);
        }
        if (loaded) orders.sync(seen); // um menu ainda vazio não quer dizer que as ordens acabaram
    }

    private static void heard(String line) {
        Config c = PaivaPack.config();
        long now = System.currentTimeMillis();
        Notebook notes = Notes.book();
        BazaarOrders.News news = orders.chat(line, ItemDrawer::id, c.bazaarTax, now);
        if (news != null && news.what() == What.FLIPPED && news.cost() > 0) FlipLog.take(notes, news.order().id(), news.order().amount(), news.cost() * news.order().amount());
        if (news != null && news.what() == What.FILLED && c.orderWatch) {
            String what = news.order().amount() + "x " + ItemDrawer.name(news.order().id());
            Alerts.show(news.order().sell() ? t("Venda completa", "Sell offer filled") : t("Compra completa", "Buy order filled"), what, Colors.READY, 1.2F);
            Offer.line(what + ". ", t("[Abrir ordens]", "[Open orders]"), ORDERS);
        }
        FlipLog.Sale sale = FlipLog.sale(notes, line, ItemDrawer::id, Purse.today());
        if (sale == null) return;
        double gain = sale.gain();
        session.add(gain, now);
        if (c.bazaarFlip) {
            Double hoped = FlipLog.hoped(notes, sale, Purse.today());
            Offer.say(t("Lucro do flip: ", "Flip profit: ") + signed(gain) + (hoped == null ? "" : t(" (previsto ", " (expected ") + signed(hoped) + ")") + t(". Hoje: ", ". Today: ") + signed(FlipLog.day(notes, Purse.today())), gain < 0 ? Colors.DANGER : Colors.READY);
        }
    }

    public static String signed(double coins) { return (coins < 0 ? "-" : "+") + Prices.format(Math.abs(coins)); }

    /** Um aviso só por vez que passam a ordem. No meio da dungeon ele espera. */
    private static void watch() {
        Prices prices = Market.prices();
        if (prices == null || prices == checked || SkyBlock.inDungeon()) return;
        checked = prices;
        List<Order> all = orders.all();
        told.keySet().retainAll(all.stream().map(Order::fresh).toList());
        List<Order> beaten = new ArrayList<>();
        for (Order o : all) {
            Standing now = standing(o);
            if (now == Standing.NEWER) continue;
            Standing before = told.put(o.fresh(), now); // encher mais um pouco não repete o aviso
            if (now == Standing.BEATEN && before != Standing.BEATEN) beaten.add(o);
        }
        if (beaten.isEmpty()) return;
        Order first = beaten.getFirst();
        double best = first.sell() ? prices.ask(first.id()) : prices.bid(first.id());
        String what = beaten.size() > 1 ? beaten.size() + t(" ordens", " orders") : ItemDrawer.name(first.id()) + ": " + coins(first.price()) + t(", agora ", ", now ") + coins(best);
        Alerts.show(t("Passaram a sua ordem", "Your order was beaten"), what, GOLD, 0.8F);
        Offer.line(what + ". ", t("[Abrir ordens]", "[Open orders]"), ORDERS);
    }

    /** O preço inteiro, como se digita na placa. */
    public static String coins(double price) { return price >= 100 && price == Math.rint(price) ? SkyTime.number(price) : String.format(java.util.Locale.ROOT, "%,.1f", price); }

    public static int color(Standing s) {
        return switch (s) {
            case READY -> Colors.READY;
            case BEATEN -> GOLD;
            case TIED, TOP -> Colors.WHITE;
            case NEWER -> Colors.DIM;
        };
    }

    public static String word(Standing s) {
        return switch (s) {
            case READY -> t("pegar", "claim");
            case BEATEN -> t("passaram", "beaten");
            case TIED -> t("empatada", "tied");
            case TOP -> t("na frente", "on top");
            case NEWER -> t("esperando preço", "waiting for prices");
        };
    }

    private static List<Row> rows() {
        if (SkyBlock.inDungeon() || !SkyBlock.active()) return List.of();
        List<Row> all = new ArrayList<>();
        for (Order o : orders.all()) {
            Standing s = standing(o);
            String value = word(s);
            double hours = s == Standing.TOP || s == Standing.TIED ? hours(o) : Double.POSITIVE_INFINITY;
            if (hours < 24 * 7) value += " " + Rankings.time(Math.max(60, hours * 3600));
            all.add(Row.bar((o.sell() ? t("Venda ", "Sell ") : t("Compra ", "Buy ")) + ItemDrawer.name(o.id()), value, color(s), o.filled() / 100.0));
        }
        return all;
    }

    private static List<Row> sample() {
        return List.of(Row.bar(t("Compra Enchanted Coal", "Buy Enchanted Coal"), t("na frente 12min", "on top 12min"), Colors.WHITE, 0.4),
                Row.bar(t("Venda Booster Cookie", "Sell Booster Cookie"), t("passaram", "beaten"), GOLD, 0.7),
                Row.bar(t("Venda Diamond", "Sell Diamond"), t("pegar", "claim"), Colors.READY, 1));
    }
}
