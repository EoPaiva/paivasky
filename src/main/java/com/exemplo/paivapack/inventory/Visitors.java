package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.GardenBook;
import com.exemplo.paivapack.core.Orders;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Visits;
import com.exemplo.paivapack.core.Visits.Cost;
import com.exemplo.paivapack.core.Visits.Offer;
import com.exemplo.paivapack.core.Visits.State;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.hud.SignHelp;
import com.exemplo.paivapack.inventory.SlotMarks.Mark;
import com.exemplo.paivapack.inventory.SlotMarks.Source;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.Garden;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Os visitantes do Garden: a lista de compras de todos juntos, quanto custa cada um e o histórico do que o jogo confirmou. Nada aqui aceita nem recusa. */
public final class Visitors {
    private static final int ACCEPT = 29;
    private static final int REFUSE = 33;
    private static final int VISITOR = 13;
    /** O Tab pode tirar o visitante antes de a mensagem chegar. */
    private static final long SETTLE = 5_000;
    /** Nomes que não viram código só trocando os espaços. */
    private static final Map<String, String> CODES = Map.of("Carrot", "CARROT_ITEM", "Potato", "POTATO_ITEM", "Cocoa Beans", "INK_SACK:3",
            "Nether Wart", "NETHER_STALK", "Sunflower", "DOUBLE_PLANT", "Enchanted Sunflower", "ENCHANTED_SUNFLOWER", "Melon Slice", "MELON",
            "Enchanted Melon Slice", "ENCHANTED_MELON", "Enchanted Cookie", "ENCHANTED_COOKIE", "Enchanted Cocoa Beans", "ENCHANTED_COCOA");

    private static final class Open {
        final Offer offer;
        /** Com o estoque de quando ela foi aberta: na entrega os itens já saíram. */
        Cost cost;
        boolean refused;
        long gone;

        Open(Offer offer) { this.offer = offer; }
    }

    private static final Map<String, Open> open = new LinkedHashMap<>();

    private Visitors() { }

    public static void register() {
        Config c = PaivaPack.config();
        SlotMarks.add(title -> (c.visitors || c.visitorList || c.visitorBook) && SkyBlock.active() && SkyBlock.area().equals("Garden") ? new Menu() : null);
        SkyBlock.onLeave(open::clear); // de volta ao Garden, abrir a oferta mostra tudo outra vez
        SkyBlock.onRead(() -> {
            if (open.isEmpty() || !SkyBlock.area().equals("Garden")) return;
            List<String> here = SkyBlock.tab().section("Visitors");
            if (here.isEmpty() && !"(0)".equals(SkyBlock.tab().value("Visitors"))) return;
            long now = System.currentTimeMillis();
            open.entrySet().removeIf(e -> {
                Open o = e.getValue();
                if (here.stream().anyMatch(l -> l.contains(e.getKey()))) {
                    o.gone = 0;
                    return false;
                }
                if (o.gone == 0) o.gone = now;
                if (now - o.gone < SETTLE) return false;
                close(e.getKey(), "", o.refused ? State.REFUSED : State.UNKNOWN, o);
                return true;
            });
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !SkyBlock.active()) return;
            String[] who = Visits.accepted(Texts.plain(message));
            if (who != null) close(who[0], who[1], State.ACCEPTED, open.remove(who[0]));
        });
    }

    private static void close(String name, String rarity, State state, Open o) {
        if (!PaivaPack.config().visitorBook) return;
        long now = System.currentTimeMillis();
        Garden.BOOK.change(b -> Visits.close(b.visits, name, rarity, state, o == null ? null : o.offer, o == null ? null : o.cost, now));
    }

    private static final class Menu implements Source {
        private String name = "";

        @Override
        public List<Mark> look(List<Slot> slots) {
            if (slots.size() <= REFUSE || !asking(slots)) return List.of();
            name = Texts.plain(slots.get(VISITOR).getItem().getHoverName()).strip();
            Open known = open.get(name);
            if (known != null) {
                if (known.cost == null || known.cost.partial()) known.cost = cost(known.offer); // os preços podem chegar depois
                return List.of();
            }
            Offer offer = Visits.read(name, SkyBlockItem.lore(slots.get(ACCEPT).getItem()));
            if (offer.needs().isEmpty()) return List.of();
            Open o = new Open(offer);
            open.put(name, o);
            o.cost = cost(offer);
            // Com a lista ao lado do menu, as linhas no chat só repetiriam o que já está à vista
            if (!PaivaPack.config().visitorList && PaivaPack.config().visitors) offer.needs().forEach((item, count) -> {
                if (count > have(item)) com.exemplo.paivapack.chat.Offer.line(name + t(" quer ", " wants ") + count + " " + item + ". ", t("[Abrir no bazar]", "[Open in bazaar]"), "bz " + item);
            });
            return List.of();
        }

        @Override
        public void clicked(int slot) {
            Open o = open.get(name);
            if (o != null) o.refused = slot == REFUSE;
        }
    }

    private static boolean asking(List<Slot> slots) { return slots.size() > ACCEPT && Texts.plain(slots.get(ACCEPT).getItem().getHoverName()).equals("Accept Offer"); }

    // ---- a conta

    /** O que está com o jogador e nos sacks, sem o que ele separou para o Composter. */
    private static long stock(String id) {
        long all = Stash.carried().getOrDefault(id, 0L) + Stash.inSacks(id);
        return Visits.free(all, Garden.BOOK.get().kept.getOrDefault(id, 0L));
    }

    private static Cost cost(Offer offer) { return Visits.cost(offer, Visitors::code, stocks()::get, Trade.NOW); }

    private static Stock stocks() { return new Stock(); }

    /** O estoque de agora, contado uma vez só por item. */
    private static final class Stock {
        private final Map<String, Long> seen = new HashMap<>();

        long get(String id) { return seen.computeIfAbsent(id, Visitors::stock); }
    }

    /** As ofertas que o jogador já abriu nesta visita ao Garden. */
    public static List<Offer> offers() { return open.values().stream().map(o -> o.offer).toList(); }

    public static Cost alone(Offer offer) { return cost(offer); }

    /** Nesta ordem, com um estoque só. */
    public static List<Cost> plan(List<Offer> queue) { return Visits.plan(queue, Visitors::code, stocks()::get, Trade.NOW); }

    /** Quanto de cada item os visitantes que estão esperando já reservam. */
    public static Map<String, Long> reserved() {
        Map<String, Long> all = new HashMap<>();
        for (Open o : open.values()) o.offer.needs().forEach((item, n) -> all.merge(code(item), (long) n, Long::sum));
        return all;
    }

    // ---- na tela

    public static List<Row> rows() {
        List<Row> rows = new ArrayList<>();
        double cost = 0;
        for (Orders.Want w : Orders.of(needs())) {
            int have = have(w.item());
            rows.add(Row.of(w.item(), Math.min(have, w.count()) + "/" + w.count(), w.left(have) == 0 ? Colors.READY : Colors.WHITE));
            cost += Trade.NOW.buy(code(w.item()), w.left(have));
        }
        if (cost > 0) rows.add(Row.of(t("Falta comprar", "Left to buy"), SkyTime.number(cost)));
        return rows;
    }

    private static Map<String, Map<String, Integer>> needs() {
        Map<String, Map<String, Integer>> all = new LinkedHashMap<>();
        open.forEach((name, o) -> all.put(name, o.offer.needs()));
        return all;
    }

    public static String code(String name) {
        String known = CODES.get(name);
        if (known == null) known = ItemDrawer.id(name);
        return known != null ? known : name.toUpperCase(Locale.ROOT).replace(' ', '_');
    }

    /** A lista de compras ao lado do inventário, do visitante e do Bazar; nula quando não há o que comprar ou o menu é outro. */
    static Board orders(AbstractContainerScreen<?> menu, String title) {
        if (open.isEmpty() || !SkyBlock.area().equals("Garden")) return null;
        List<Slot> slots = menu.getMenu().slots;
        boolean asking = !(menu instanceof InventoryScreen) && asking(slots);
        if (!(menu instanceof InventoryScreen) && !asking && !Orders.shop(title)) return null;
        Prices now = Market.prices();
        List<Board.Line> lines = new ArrayList<>();
        if (asking && PaivaPack.config().visitorBook) about(open.get(Texts.plain(slots.get(VISITOR).getItem().getHoverName()).strip()), lines);
        double cost = 0;
        for (Orders.Want w : Orders.of(needs())) {
            String id = code(w.item());
            int have = have(w.item());
            int left = w.left(have);
            long sack = Math.min(left, Visits.free(Stash.inSacks(id), Garden.BOOK.get().kept.getOrDefault(id, 0L)));
            long shop = left - sack;
            double coins = Trade.NOW.buy(id, shop);
            cost += coins;
            List<Row> more = new ArrayList<>();
            w.by().forEach((who, count) -> more.add(Row.of(who, SkyTime.number(count))));
            if (coins > 0) more.add(Row.of(t("Cada um", "Each"), SkyTime.number(coins / shop)));
            if (shop > 0 && coins > 0 && !Trade.sure(id, shop)) more.add(Row.text(t("Estimativa: faltam ofertas à vista", "Estimate: not enough offers in sight")));
            String sub = left == 0 ? t("já está com você", "you have it") : t("tem ", "have ") + have + t(" de ", " of ") + Words.whole(w.count())
                    + (sack > 0 ? t(", sacks ", ", sacks ") + SkyTime.number(sack) : "") + (coins > 0 ? ", " + SkyTime.number(coins) : "");
            String buy = Orders.buy(w.item(), now != null && !now.bazaar(id) && now.buy(id) > 0);
            String sacks = left == 0 ? null : "gfs " + id + " " + left;
            boolean drawn = ItemDrawer.catalog() != null && ItemDrawer.catalog().get(id) != null;
            lines.add(new Board.Line(drawn ? ItemDrawer.of(id) : new ItemStack(Items.PAPER), w.item(), left == 0 ? Colors.DIM : Colors.WHITE, sub, left == 0 ? t("pronto", "done") : Words.whole(left),
                    left == 0 ? Colors.READY : Colors.WHITE, more, shop == 0 && left > 0 ? sacks : buy, sacks, () -> {
                if (shop == 0 && left > 0) {
                    KeyCommands.send(sacks);
                    return;
                }
                SignHelp.missing((int) shop, t("para os visitantes: ", "for visitors: ") + w.item());
                KeyCommands.send(buy);
            }));
        }
        int count = open.size();
        String note = count + (count == 1 ? t(" visitante", " visitor") : t(" visitantes", " visitors")) + (cost > 0 ? t(", falta ", ", left to buy ") + SkyTime.number(cost) : "");
        return new Board(t("Compras", "Shopping list"), note, null, lines);
    }

    /** O que esta oferta custa por moeda do Garden, e se ela costuma custar isso. */
    private static void about(Open o, List<Board.Line> lines) {
        if (o == null || o.cost == null) return;
        GardenBook book = Garden.BOOK.get();
        Offer offer = o.offer;
        double each = o.cost.each(offer.coin());
        lines.add(Board.Line.plain(t("Custa", "Costs"), o.cost.all() > 0 ? (o.cost.partial() ? t("mais de ", "over ") : "") + SkyTime.number(o.cost.all()) : t("sem preço", "no price"), Colors.WHITE));
        if (!Double.isNaN(each)) {
            double usual = Visits.sum(book.visits, v -> v.label.equals(offer.label())).median();
            lines.add(Board.Line.plain(t("Por ", "Per ") + offer.label() + t(", recebe ", ", you get ") + offer.coin(), SkyTime.number(each), Double.isNaN(usual) ? Colors.WHITE : each <= usual ? Colors.READY : Colors.DANGER));
            if (!Double.isNaN(usual)) lines.add(Board.Line.plain(t("A sua mediana", "Your median"), SkyTime.number(usual), Colors.DIM));
        }
        lines.add(Board.Line.head(t("De todos", "For everyone")));
    }

    static int have(String name) {
        int count = 0;
        for (ItemStack item : Minecraft.getInstance().player.getInventory().getNonEquipmentItems()) {
            if (Texts.plain(item.getHoverName()).strip().equals(name)) count += item.getCount();
        }
        return count;
    }
}
