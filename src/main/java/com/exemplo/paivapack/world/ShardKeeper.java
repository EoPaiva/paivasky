package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Attributes;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.ForestText;
import com.exemplo.paivapack.core.Fusion;
import com.exemplo.paivapack.core.Fusion.Answer;
import com.exemplo.paivapack.core.Fusion.Route;
import com.exemplo.paivapack.core.Fusion.Step;
import com.exemplo.paivapack.core.Later;
import com.exemplo.paivapack.core.ShardStock;
import com.exemplo.paivapack.core.ShardStock.Book;
import com.exemplo.paivapack.core.ShardStock.Pin;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.core.Visits;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.Market;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.inventory.SlotMarks;
import com.exemplo.paivapack.inventory.SlotMarks.Mark;
import com.exemplo.paivapack.inventory.Trade;
import com.exemplo.paivapack.paint.Colors;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Os shards do jogador e o plano de fusão. Marca o que escolher na Fusion Machine; quem clica é o jogador. */
public final class ShardKeeper {
    public static final Vault<Book> BOOK = new Vault<>("shards", Book.class, Book::new);
    private static final Pattern MENU = Pattern.compile("(?:\\((\\d+)/(\\d+)\\) )?(Hunting Box|Attribute Menu|Fusion Box)");
    private static final long FRESH = 60_000;

    private static Fusion.Table table;
    private static ShardStock stock = new ShardStock();
    private static final Later<Answer> work = new Later<>();
    private static Answer answer;
    private static Set<Integer> confirm = Set.of();
    private static long confirmed;
    private static int seenItems;
    private static int ticks;

    private ShardKeeper() { }

    /** Só é lida quando alguém usa: são mais de cem mil fusões. */
    public static synchronized Fusion.Table table() {
        if (table == null) {
            try (var in = ShardKeeper.class.getResourceAsStream("/assets/paivapack/dados/fusoes.txt")) {
                table = Fusion.Table.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return table;
    }

    /** As páginas da caixa vistas desde que ela abriu. */
    public static ShardStock stock() { return stock; }

    private static boolean on() { return (PaivaPack.config().fusionPlan || PaivaPack.config().shardBudget || PaivaPack.config().boxValue || PaivaPack.config().shardSale) && SkyBlock.active() && BOOK.ready(); }

    /** Os menus em que o plano aparece ao lado. */
    public static boolean menu(String title) { return MENU.matcher(title).matches() || title.equals("Shard Fusion"); }

    public static void register() {
        Config c = PaivaPack.config();
        SlotMarks.add(title -> {
            if (!on()) return null;
            seenItems = 0;
            Matcher m = MENU.matcher(title);
            if (m.matches()) {
                int page = m.group(1) == null ? 1 : Integer.parseInt(m.group(1));
                int of = m.group(2) == null ? 1 : Integer.parseInt(m.group(2));
                boolean box = m.group(3).equals("Hunting Box");
                boolean machine = m.group(3).equals("Fusion Box");
                return slots -> {
                    read(slots, page, box ? of : 0);
                    return machine ? marks(slots) : List.of();
                };
            }
            if (title.equals("Shard Fusion")) return ShardKeeper::marks;
            return title.equals("Confirm Fusion") ? slots -> {
                confirming(slots);
                return List.of();
            } : null;
        });
        Hud.add(new Panel("fusao", "Fusão de shards", "Shard fusion", Stack.Side.RIGHT, () -> c.fusionPlan && c.fusionPanel, ShardKeeper::rows, () -> List.of(
                Row.big("Thyst", "3/12", Colors.WHITE), Row.of(t("Fundir 5 vezes", "Fuse 5 times"), "Grove + Mist"))));
        com.exemplo.paivapack.Profile.onChange(p -> {
            stock = new ShardStock();
            work.forget();
            answer = null;
            confirm = Set.of();
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay && on()) heard(Texts.plain(message).strip(), System.currentTimeMillis()); });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (++ticks % 20 != 0 || !on()) return;
            if (mc.gui.screen() == null) stock.closed();
            think();
        });
    }

    // ---- leitura

    private static String id(Slot s) {
        if (s.container instanceof Inventory || !s.hasItem()) return null;
        Attributes.Held h = Attributes.held(Texts.plain(s.getItem().getHoverName()), SkyBlockItem.lore(s.getItem()));
        return h == null ? null : h.shard().id();
    }

    /** @param of quantas páginas a Hunting Box tem; zero nos outros menus */
    private static void read(List<Slot> slots, int page, int of) {
        int now = 1;
        for (Slot s : slots) now = 31 * now + System.identityHashCode(s.getItem());
        if (now == seenItems) return;
        seenItems = now;
        Map<String, Integer> own = new HashMap<>();
        Map<String, Attributes.Held> held = new HashMap<>();
        boolean whole = true;
        for (Slot s : slots) {
            if (s.container instanceof Inventory || !s.hasItem()) continue;
            List<String> lore = SkyBlockItem.lore(s.getItem());
            whole &= lore.stream().noneMatch(l -> l.strip().startsWith("Query: "));
            Attributes.Held h = Attributes.held(Texts.plain(s.getItem().getHoverName()), lore);
            if (h == null) continue;
            if (lore.stream().anyMatch(l -> l.contains("Owned: "))) own.put(h.shard().id(), h.owned());
            if (h.level() > 0 || h.next() > 0) held.put(h.shard().id(), h);
            double per = h.level() > 0 ? measured(h, lore) : -1;
            if (per > 0 && !Double.valueOf(per).equals(BOOK.get().per.get(h.shard().id()))) BOOK.change(b -> b.per.put(h.shard().id(), per));
        }
        if (own.isEmpty() && held.isEmpty()) return;
        Book b = BOOK.get();
        boolean news = of > 0 && !own.isEmpty() ? stock.page(b, page, of, own, whole, System.currentTimeMillis()) : false;
        if (of == 0) news |= ShardStock.shown(b, own, System.currentTimeMillis());
        for (var e : held.entrySet()) {
            news |= !Integer.valueOf(e.getValue().level()).equals(b.level.put(e.getKey(), e.getValue().level()));
            news |= !Integer.valueOf(e.getValue().next()).equals(b.next.put(e.getKey(), e.getValue().next()));
        }
        if (news) BOOK.change(x -> { });
    }

    /** O efeito escrito no item, juntando as linhas até a primeira vazia. */
    private static double measured(Attributes.Held h, List<String> lore) {
        StringBuilder text = new StringBuilder();
        for (String line : lore) {
            if (text.isEmpty() && !line.strip().startsWith("Grants ")) continue;
            if (line.isBlank()) break;
            text.append(line.strip()).append(' ');
        }
        return text.isEmpty() ? -1 : com.exemplo.paivapack.core.ShardEffects.measured(h.shard().id(), h.level(), text.toString().strip());
    }

    private static void confirming(List<Slot> slots) {
        Set<Integer> all = new HashSet<>();
        for (Slot s : slots) {
            Integer at = table().byId().get(id(s));
            if (at != null) all.add(at);
        }
        if (all.isEmpty()) return;
        confirm = all;
        confirmed = System.currentTimeMillis();
    }

    private static void heard(String text, long now) {
        ForestText.Shard caught = ForestText.caught(text);
        if (caught != null) {
            String id = id(caught.name());
            if (id != null) BOOK.change(b -> ShardStock.hunted(b, id, caught.count(), now));
            return;
        }
        ForestText.Shard sent = ForestText.sent(text);
        if (sent != null) {
            String id = id(sent.name());
            if (id != null) BOOK.change(b -> b.add(id, sent.count()));
            return;
        }
        ForestText.Syphon syphon = ForestText.syphon(text);
        if (syphon != null) {
            Attributes.Shard s = Attributes.skill(syphon.ability());
            if (s != null) BOOK.change(b -> {
                b.add(s.id(), -syphon.count());
                b.level.put(s.id(), syphon.level());
                b.next.put(s.id(), syphon.next());
            });
            return;
        }
        ForestText.Shard fused = ForestText.fused(text);
        Integer out = fused == null ? null : table().byId().get(id(fused.name()));
        if (out == null) return;
        Step next = step();
        boolean mine = next != null && next.out() == out;
        BOOK.change(b -> ShardStock.fused(b, table(), out, fused.count(), now - confirmed < FRESH ? confirm : Set.of(), mine ? next.a() : -1, mine ? next.b() : -1, now));
        confirm = Set.of();
    }

    private static String id(String name) {
        Attributes.Shard s = Attributes.named(name);
        return s == null ? null : s.id();
    }

    // ---- o plano

    /** Quantos o jogador quer ter no fim. */
    public static long want(Pin p) {
        if (p.level == 0) return p.count;
        Book b = BOOK.get();
        for (Fusion.Shard s : table().shards()) {
            if (!s.id().equals(p.id)) continue;
            Attributes.Shard a = Attributes.named(s.name());
            return a == null ? 0 : Attributes.toLevel(a, b.level.getOrDefault(p.id, 0), b.next.getOrDefault(p.id, 0), p.level);
        }
        return 0;
    }

    public static Visits.Rates rates() { return Trade.at(Market.prices(), Trade.alone()); }

    /** A resposta da meta atual; nula enquanto a conta não sai ou sem meta. */
    public static Answer answer() { return answer; }

    /** A resposta já é da meta de agora. */
    public static boolean fresh() { return work.fresh(); }

    public static void think() {
        Book b = BOOK.get();
        Pin p = b.pin;
        if (p == null || p.id.isEmpty()) {
            answer = null;
            return;
        }
        Map<String, Long> own = ShardStock.copy(b.own);
        Map<String, Long> kept = ShardStock.copy(b.kept);
        boolean alone = Trade.alone();
        boolean worth = b.worth;
        String id = p.id;
        long want = want(p);
        Visits.Rates rates = rates();
        record Key(String id, long want, Map<String, Long> own, Map<String, Long> kept, boolean alone, boolean worth, Object prices) { }
        Answer now = work.ask(new Key(id, want, own, kept, alone, worth, Market.prices()), () -> {
            Fusion.Table t = table();
            Integer at = t.byId().get(id);
            if (at == null) return null;
            int n = t.shards().size();
            long[] mine = new long[n];
            long[] safe = new long[n];
            for (int i = 0; i < n; i++) {
                mine[i] = own.getOrDefault(t.shards().get(i).id(), 0L);
                safe[i] = kept.getOrDefault(t.shards().get(i).id(), 0L);
            }
            return Fusion.solve(t, new Fusion.Goal(at, want, false, worth), new Fusion.Purse(mine, safe, !alone, rates));
        });
        if (work.fresh()) answer = now;
    }

    /** A próxima fusão que já cabe no estoque, ou nula se falta comprar ou caçar antes. */
    public static Step step() {
        Route r = answer == null ? null : answer.best();
        if (r == null) return null;
        Book b = BOOK.get();
        for (Step s : r.steps()) {
            var one = table().shards().get(s.a());
            var two = table().shards().get(s.b());
            long free = b.own(one.id()) - (s.a() == s.b() ? two.need() : 0);
            if (free >= one.need() && b.own(two.id()) >= two.need()) return s;
        }
        return null;
    }

    private static List<Mark> marks(List<Slot> slots) {
        Step s = PaivaPack.config().fusionMarks ? step() : null;
        if (s == null) return List.of();
        var all = table().shards();
        List<Mark> marks = new ArrayList<>();
        for (Slot slot : slots) {
            String id = id(slot);
            if (id == null) continue;
            String order = id.equals(all.get(s.out()).id()) ? "3" : id.equals(all.get(s.a()).id()) ? s.a() == s.b() ? "1 2" : "1" : id.equals(all.get(s.b()).id()) ? "2" : null;
            if (order != null) marks.add(new Mark(slot.index, order, "", Colors.READY, 0.8, null));
        }
        return marks;
    }

    private static List<Row> rows() {
        Answer a = answer;
        Pin p = BOOK.ready() ? BOOK.get().pin : null;
        if (a == null || p == null || a.need() == 0 || a.best() == null) return List.of();
        var all = table().shards();
        Integer at = table().byId().get(p.id);
        if (at == null) return List.of();
        List<Row> rows = new ArrayList<>();
        rows.add(Row.big(all.get(at).name(), BOOK.get().own(p.id) + "/" + want(p), Colors.WHITE));
        Step s = step();
        if (s != null) rows.add(Row.of(s.times() == 1 ? t("Fundir 1 vez", "Fuse once") : t("Fundir " + s.times() + " vezes", "Fuse " + s.times() + " times"), all.get(s.a()).name() + " + " + all.get(s.b()).name()));
        else if (!a.best().buy().isEmpty()) {
            var first = a.best().buy().entrySet().iterator().next();
            rows.add(Row.of(Trade.alone() ? t("Caçar", "Hunt") : t("Comprar", "Buy"), first.getValue() + " " + all.get(first.getKey()).name()));
        }
        return rows;
    }
}
