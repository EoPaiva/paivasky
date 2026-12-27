package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.FishTrips;
import com.exemplo.paivapack.core.FishTrips.Expense;
import com.exemplo.paivapack.core.FishTrips.Leg;
import com.exemplo.paivapack.core.FishTrips.Money;
import com.exemplo.paivapack.core.FishTrips.Side;
import com.exemplo.paivapack.core.FishTrips.Trip;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Visits;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.inventory.ItemDrawer;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.FishKeeper;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/** O que a pesca rendeu: a pescaria de agora, as de antes e o que rende mais por hora. */
public final class FishScreen extends InkScreen {
    private enum Page { NOW, COMPARE, PAST }

    private enum By { FLUID, ISLAND, ROD, BAIT }

    private static final float ROW = 54;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private Page page = FishKeeper.now() == null && !FishKeeper.BOOK.get().trips.isEmpty() ? Page.PAST : Page.NOW;
    private By by = By.FLUID;
    private Trip open;
    private boolean typed;
    private long made;
    private int madeAt = -1;
    private Money money;
    private List<Side> sides = List.of();
    private final Map<Trip, Money> each = new HashMap<>();
    private final Map<String, ItemStack> icons = new HashMap<>();

    public FishScreen() { super("PaivaSky", null); }

    private static FishTrips.Book book() { return FishKeeper.BOOK.get(); }

    private void go(Page next, Trip trip) {
        page = next;
        open = trip;
        input = null;
        typing = null;
        made = 0;
        enter();
    }

    private Trip shown() { return open != null ? open : FishKeeper.now(); }

    private void refresh() {
        long now = System.currentTimeMillis();
        if (now - made < 1000 && (madeAt == FishKeeper.BOOK.changes() || now - made < 250)) return;
        made = now;
        madeAt = FishKeeper.BOOK.changes();
        if (open != null && !book().trips.contains(open)) open = null; // outro perfil
        Visits.Rates rates = FishKeeper.rates();
        Trip t = shown();
        money = t == null ? null : FishTrips.money(t, rates);
        sides = page == Page.COMPARE ? FishTrips.compare(book().trips, name(by), rates) : List.of();
        each.clear();
        if (page == Page.PAST) for (Trip one : book().trips) if (one.end > 0) each.put(one, FishTrips.money(one, rates));
    }

    private static Function<Leg, String> name(By by) {
        return switch (by) {
            case FLUID -> l -> l.lava ? "Lava" : t("Água", "Water");
            case ISLAND -> l -> l.where;
            case ROD -> l -> l.rod.isEmpty() ? t("Outra vara", "Another rod") : ItemDrawer.name(l.rod);
            case BAIT -> l -> l.bait.isEmpty() ? l.unsure ? t("Isca não vista", "Bait not seen") : t("Sem isca", "No bait") : ItemDrawer.name(l.bait);
        };
    }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        float at = w - margin;
        for (Page p : List.of(Page.PAST, Page.COMPARE, Page.NOW)) {
            String name = switch (p) {
                case NOW -> t("Agora", "Now");
                case COMPARE -> t("Comparar", "Compare");
                case PAST -> t("Histórico", "History");
            };
            at -= pillWidth(name);
            pill("page:" + p.name().toLowerCase(Locale.ROOT), name, at, top - 20 * s, pillWidth(name), 28 * s, page == p, () -> go(p, null));
            at -= 10 * s;
        }
        float base = top + (tall ? 88 : 46) * s;
        float bottom = h - (tall ? 56 : 22) * s;
        Style big = tall ? Style.TITLE : Style.TITLE_SMALL;
        if (!FishKeeper.BOOK.ready()) {
            title(big, t("Lendo a sua pesca", "Reading your fishing"), margin, base, Colors.WHITE);
            return;
        }
        refresh();
        float y = base + (tall ? 30 : 12) * s;
        float width = w - 2 * margin;
        if (page == Page.COMPARE) compare(big, margin, base, y, width, bottom);
        else if (page == Page.PAST && open == null) past(big, margin, base, y, width, bottom);
        else trip(big, margin, base, y, width, bottom);
    }

    // ---- peças

    private void right(Type type, String text, float end, float base, int color) { ink.text(type, text, end - type.width(text), base, Colors.argb(1, color)); }

    private void dim(String text, float x, float base, float width) { ink.text(Style.DETAIL.at(s), Style.DETAIL.at(s).fit(text, width), x, base, Colors.argb(1, Colors.DIM)); }

    private void story(String text, float x, float y, float width) {
        furthest = 0;
        Type body = Style.BODY.at(s);
        for (String l : body.wrap(text, Math.min(width, 680 * s))) {
            ink.text(body, l, x, y, Colors.argb(1, Colors.DIM));
            y += 25 * s;
        }
    }

    private float facts(List<String[]> all, float x, float y, float width) {
        Type small = Style.LABEL.at(s);
        Type number = Style.ROW.at(s);
        float at = x;
        for (String[] f : all) {
            float need = Math.max(small.width(f[0]), number.width(f[1]));
            if (at > x && at + need > x + width) {
                at = x;
                y += 54 * s;
            }
            ink.text(small, f[0], at, y, Colors.argb(1, Colors.DIM));
            ink.text(number, f[1], at, y + 25 * s, Colors.argb(1, f.length > 2 ? Integer.parseInt(f[2]) : Colors.WHITE));
            at += need + 36 * s;
        }
        return y + 44 * s;
    }

    private static String coins(double value) { return Double.isNaN(value) ? "?" : SkyTime.number(value); }

    private static String hour(Money m) {
        double h = m.hour(m.margin());
        return Double.isNaN(h) ? t("Medindo ritmo", "Measuring pace") : coins(h) + t(" por hora", " per hour");
    }

    private static String color(double value) { return "" + (value >= 0 ? Colors.READY : Colors.DANGER); }

    private ItemStack icon(String id) {
        return icons.computeIfAbsent(id, i -> ItemDrawer.catalog() == null || ItemDrawer.catalog().get(i) == null ? ItemStack.EMPTY : ItemDrawer.of(i));
    }

    private void rule(float x, float y, float width) { ink.rect(x, y, width, line(), Colors.argb(0.1, Colors.WHITE)); }

    private void end(float x, float from, float width, float bottom, float content) {
        noWindow();
        furthest = Math.max(0, content - (bottom - from));
        rail(x + width + 16 * s, from, bottom, content);
    }

    // ---- uma pescaria

    private void trip(Style big, float x, float base, float y, float width, float bottom) {
        Trip t = shown();
        if (t == null || money == null) {
            title(big, t("Pesca", "Fishing"), x, base, Colors.WHITE);
            story(t("Jogue a vara e o mod começa a contar: o que você pesca, as iscas que gasta de verdade e quanto sobra por hora. Parado por três minutos, o relógio para sozinho.",
                    "Cast your rod and the mod starts counting: what you catch, the baits you really use and what is left per hour. After three idle minutes the clock stops by itself."), x, y + 20 * s, width);
            return;
        }
        Money m = money;
        double h = m.hour(m.margin());
        title(big, Double.isNaN(h) ? t("Medindo ritmo", "Measuring pace") : coins(h) + t(" por hora", " per hour"), x, base, Double.isNaN(h) ? Colors.WHITE : h >= 0 ? Colors.READY : Colors.DANGER);
        float from = y;
        window(from, bottom);
        y -= scroll;
        List<String[]> top = new ArrayList<>();
        top.add(new String[] {m.partial() ? t("Margem, parcial", "Margin, partial") : t("Margem", "Margin"), coins(m.margin()), color(m.margin())});
        top.add(new String[] {t("Itens", "Items"), coins(m.loot())});
        if (m.coins() > 0) top.add(new String[] {t("Moedas pescadas", "Coins caught"), coins(m.coins())});
        top.add(new String[] {t("Iscas", "Baits"), m.baits() > 0 ? "-" + coins(m.baits()) : t.legs.stream().anyMatch(l -> l.unsure) ? t("não vistas", "not seen") : "0"});
        if (m.expenses() > 0) top.add(new String[] {t("Outras despesas", "Other expenses"), "-" + coins(m.expenses())});
        if (!m.best().isEmpty()) top.add(new String[] {t("Sem o maior drop", "Without the top drop"), Double.isNaN(h) ? coins(m.without()) : coins(m.hour(m.without())) + t(" por hora", " per hour")});
        top.add(new String[] {t("Tempo pescando", "Time fishing"), SkyTime.span(m.time())});
        int casts = t.legs.stream().mapToInt(l -> l.casts).sum();
        top.add(new String[] {t("Capturas", "Catches"), t.catches() + t(" em ", " in ") + casts + (casts == 1 ? t(" arremesso", " cast") : t(" arremessos", " casts"))});
        y = facts(top, x, y + 14 * s, width) + 6 * s;
        if (open == null) {
            String stop = t("Encerrar pescaria", "End this trip");
            pill("end", stop, x, y, pillWidth(stop), 32 * s, false, () -> {
                FishKeeper.end();
                go(Page.PAST, null);
            });
            field("cost", "", t("Outra despesa: 100k gelo", "Another expense: 100k ice"), x + pillWidth(stop) + 28 * s, y - 4 * s, 260 * s, 40, text -> {
                if (typed) return;
                Expense e = FishTrips.expense(text);
                if (e == null) return;
                typed = true; // o campo pode terminar duas vezes: por Enter e por perder o foco
                FishKeeper.BOOK.change(b -> t.expenses.add(e));
                made = 0;
            });
            if (input == null || !"cost".equals(typing)) typed = false;
            y += 52 * s;
        }
        boolean npc = PaivaPack.config().fishingNpc;
        float at = word("market", t("Vendendo no mercado", "Selling on the market"), x, y + 14 * s, !npc, () -> npc(false)) + 24 * s;
        word("npc", t("Vendendo no NPC", "Selling to the NPC"), at, y + 14 * s, npc, () -> npc(true));
        y += 36 * s;
        Map<String, Long> items = new TreeMap<>();
        Map<String, Long> shared = new TreeMap<>();
        Map<String, Long> baits = new TreeMap<>();
        for (Leg l : t.legs) {
            l.items.forEach((id, n) -> items.merge(id, n, Long::sum));
            l.shared.forEach((id, n) -> shared.merge(id, n, Long::sum));
            l.baits.forEach((id, n) -> baits.merge(id, n, Long::sum));
        }
        for (var e : m.lines().entrySet()) y = item(e.getKey(), items.get(e.getKey()), shared.getOrDefault(e.getKey(), 0L), coins(e.getValue()), Colors.WHITE, x, y, width);
        for (String id : m.missing()) y = item(id, items.getOrDefault(id, baits.getOrDefault(id, 0L)), 0, t("sem preço", "no price"), Colors.DIM, x, y, width);
        for (var e : baits.entrySet()) if (!m.missing().contains(e.getKey())) y = item(e.getKey(), e.getValue(), 0, "-" + coins(FishKeeper.rates().buy(e.getKey(), e.getValue())), Colors.DANGER, x, y, width);
        for (Expense e : List.copyOf(t.expenses)) {
            spot("expense:" + e.name, x, y, width, ROW * s, () -> {
                FishKeeper.BOOK.change(b -> t.expenses.remove(e));
                made = 0;
            });
            ink.text(Style.ROW.at(s), Style.ROW.at(s).fit(e.name.isEmpty() ? t("Outra despesa", "Another expense") : e.name, width - 200 * s), x + 42 * s, y + 24 * s, Colors.argb(1, Colors.WHITE));
            dim(t("Clique para tirar", "Click to remove"), x + 42 * s, y + 42 * s, width - 200 * s);
            right(Style.VALUE.at(s), "-" + coins(e.coins), x + width, y + 33 * s, Colors.DANGER);
            rule(x, y + ROW * s - line(), width);
            y += ROW * s;
        }
        if (t.legs.size() > 1) {
            y += 26 * s;
            ink.text(Style.ROW.at(s), t("Trechos", "Stretches"), x, y, Colors.argb(1, Colors.WHITE));
            y += 12 * s;
            for (Leg l : t.legs) {
                Money one = FishTrips.money(List.of(l), List.of(), FishKeeper.rates());
                ink.text(Style.ROW.at(s), Style.ROW.at(s).fit(l.where + ", " + name(By.FLUID).apply(l).toLowerCase(Locale.ROOT), width - 220 * s), x, y + 24 * s, Colors.argb(1, Colors.WHITE));
                dim(name(By.ROD).apply(l) + ", " + name(By.BAIT).apply(l) + ", " + SkyTime.span(l.time), x, y + 42 * s, width - 220 * s);
                right(Style.VALUE.at(s), hour(one), x + width, y + 33 * s, Colors.WHITE);
                rule(x, y + ROW * s - line(), width);
                y += ROW * s;
            }
        }
        end(x, from, width, bottom, y + scroll - from + 20 * s);
    }

    private void npc(boolean on) {
        PaivaPack.config().fishingNpc = on;
        PaivaPack.config().save();
        made = 0;
    }

    private float item(String id, long n, long shared, String value, int color, float x, float y, float width) {
        ItemStack icon = icon(id);
        if (!icon.isEmpty()) item(icon, x, y + 12 * s, 28 * s, false);
        ink.text(Style.ROW.at(s), Style.ROW.at(s).fit(ItemDrawer.name(id), width - 200 * s), x + 42 * s, y + 24 * s, Colors.argb(1, Colors.WHITE));
        dim(Words.whole(n) + (shared > 0 ? ", " + shared + t(" de loot share", " from loot share") : ""), x + 42 * s, y + 42 * s, width - 200 * s);
        right(Style.VALUE.at(s), value, x + width, y + 33 * s, color);
        rule(x, y + ROW * s - line(), width);
        return y + ROW * s;
    }

    // ---- comparar

    private void compare(Style big, float x, float base, float y, float width, float bottom) {
        title(big, t("O que rende mais", "What pays more"), x, base, Colors.WHITE);
        float at = x;
        for (By b : By.values()) {
            String name = switch (b) {
                case FLUID -> t("Água ou lava", "Water or lava");
                case ISLAND -> t("Ilha", "Island");
                case ROD -> t("Vara", "Rod");
                case BAIT -> t("Isca", "Bait");
            };
            at = word("by:" + b.name().toLowerCase(Locale.ROOT), name, at, y + 18 * s, by == b, () -> {
                by = b;
                made = 0;
                enter();
            }) + 24 * s;
        }
        y += 40 * s;
        if (sides.isEmpty()) {
            story(t("Ainda não há pescaria para comparar.", "No fishing trips to compare yet."), x, y + 14 * s, width);
            return;
        }
        float from = y;
        window(from, bottom);
        y -= scroll;
        double most = sides.stream().mapToDouble(o -> o.money().hour(o.money().margin())).filter(v -> v > 0).max().orElse(1);
        int i = 0;
        for (Side o : sides) {
            Money m = o.money();
            double h = m.hour(m.margin());
            ink.fade(arrive(i++));
            ink.text(Style.ROW.at(s), Style.ROW.at(s).fit(o.name(), width - 260 * s), x, y + 24 * s, Colors.argb(1, Colors.WHITE));
            dim(SkyTime.span(m.time()) + ", " + (o.catches() == 1 ? t("1 captura", "1 catch") : o.catches() + t(" capturas", " catches")) + t(", iscas ", ", baits ") + coins(m.baits()) + (m.partial() ? t(", conta parcial", ", partial") : ""), x, y + 43 * s, width - 260 * s);
            right(Style.VALUE.at(s), hour(m), x + width, y + 24 * s, Double.isNaN(h) ? Colors.DIM : h >= 0 ? Colors.WHITE : Colors.DANGER);
            if (!Double.isNaN(h) && !m.best().isEmpty()) right(Style.DETAIL.at(s), t("sem o maior drop, ", "without the top drop, ") + coins(m.hour(m.without())), x + width, y + 43 * s, Colors.DIM);
            bar(x, y + 56 * s, width, (float) Math.clamp(Double.isNaN(h) ? 0 : h / most, 0, 1), Colors.WHITE, 0.9);
            ink.fade(1);
            y += 76 * s;
        }
        end(x, from, width, bottom, y + scroll - from);
    }

    // ---- as de antes

    private void past(Style big, float x, float base, float y, float width, float bottom) {
        title(big, t("Pescarias", "Fishing trips"), x, base, Colors.WHITE);
        List<Trip> all = book().trips.stream().filter(t -> t.end > 0).toList().reversed();
        if (all.isEmpty()) {
            story(t("Nenhuma pescaria encerrada ainda. Quando terminar, clique em Encerrar pescaria e ela fica guardada aqui.", "No finished trips yet. When you are done, click End this trip and it is kept here."), x, y + 20 * s, width);
            return;
        }
        float from = y + 10 * s;
        window(from, bottom);
        y = from - scroll;
        for (int i = 0; i < all.size(); i++, y += 60 * s) {
            if (y + 60 * s < from || y > bottom) continue;
            Trip t = all.get(i);
            Money m = each.get(t);
            if (m == null) continue;
            ink.fade(arrive(i));
            boolean over = spot("trip:" + i, x, y, width, 60 * s, () -> go(Page.PAST, t));
            String where = String.join(", ", t.legs.stream().map(l -> l.where).distinct().toList());
            ink.text(Style.ROW.at(s), Style.ROW.at(s).fit(where, width - 260 * s), x, y + 26 * s, Colors.argb(over ? 1 : 0.92, Colors.WHITE));
            dim(Instant.ofEpochMilli(t.start).atZone(ZoneId.systemDefault()).format(DAY) + ", " + SkyTime.span(m.time()) + (m.best().isEmpty() ? "" : ", " + ItemDrawer.name(m.best())), x, y + 45 * s, width - 260 * s);
            right(Style.VALUE.at(s), coins(m.margin()), x + width, y + 26 * s, m.margin() >= 0 ? Colors.WHITE : Colors.DANGER);
            right(Style.DETAIL.at(s), hour(m), x + width, y + 45 * s, Colors.DIM);
            rule(x, y + 60 * s - line(), width);
            ink.fade(1);
        }
        end(x, from, width, bottom, all.size() * 60 * s);
    }

    @Override
    public void onClose() {
        if (open != null) go(Page.PAST, null);
        else super.onClose();
    }
}
