package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.FishTrips;
import com.exemplo.paivapack.core.FishTrips.Expense;
import com.exemplo.paivapack.core.FishTrips.Leg;
import com.exemplo.paivapack.core.FishTrips.Money;
import com.exemplo.paivapack.core.FishTrips.Side;
import com.exemplo.paivapack.core.FishTrips.Trip;
import com.exemplo.paivapack.core.FishingLog;
import com.exemplo.paivapack.core.ItemNames;
import com.exemplo.paivapack.core.Notebook;
import com.exemplo.paivapack.core.Rarity;
import com.exemplo.paivapack.core.SeaCreatures;
import com.exemplo.paivapack.core.SeaRecords;
import com.exemplo.paivapack.core.SkillLog;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.TrophyBook;
import com.exemplo.paivapack.core.Visits;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.inventory.ItemDrawer;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Kit;
import com.exemplo.paivapack.paint.Kit.Glyph;
import com.exemplo.paivapack.world.Activity;
import com.exemplo.paivapack.world.FishKeeper;
import com.exemplo.paivapack.world.Fishing;
import com.exemplo.paivapack.world.SkyBlock;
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
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/** A sua pesca: o que ela rende, as criaturas, os troféus e as pescarias de antes. */
public final class FishScreen extends KitScreen {
    private enum Page { NOW, CREATURES, TROPHIES, COMPARE, PAST }

    private enum By { FLUID, ISLAND, ROD, BAIT }

    /** Uma linha do que a pescaria deu ou gastou. */
    private record Good(String name, String note, String value, int color, ItemStack icon) { }

    private record Stretch(String name, String note, String value) { }

    private static final float PAD = 16;
    private static final int GOOD = 0xFF000000 | Colors.READY;
    private static final String[] RANKS = {"COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY"};
    /** Bronze, prata, ouro e diamante. */
    private static final int[] TINTS = {0xFFD9996B, 0xFFC9CED6, 0xFFFFD58A, 0xFF8FE3F2};
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private final Scroller list = new Scroller();
    private final Scroller side = new Scroller();
    private Page page = FishKeeper.now() == null && !FishKeeper.BOOK.get().trips.isEmpty() ? Page.PAST : Page.NOW;
    private By by = By.FLUID;
    /** Na página das criaturas, só esta sessão ou tudo; na dos troféus, peixes ou sapos. */
    private boolean ever;
    private boolean frogs = SkyBlock.area().equals("Lotus Atoll");
    /** A que está aberta no histórico. */
    private Trip selected;
    private String cost = "";

    private long made;
    private int madeAt = -1;
    private Money money;
    private List<Good> goods = List.of();
    private List<Stretch> stretches = List.of();
    private List<Side> sides = List.of();
    private List<Trip> past = List.of();
    private final Map<Trip, Money> each = new HashMap<>();
    private final Map<String, ItemStack> icons = new HashMap<>();

    public FishScreen() {
        super(t("Pesca", "Fishing"), null);
        focus = id(page);
    }

    private static String id(Page p) { return "page:" + p.name().toLowerCase(Locale.ROOT); }

    private static FishTrips.Book book() { return FishKeeper.BOOK.get(); }

    private void go(Page next) {
        page = next;
        edit = null;
        fresh();
    }

    /** O que se vê mudou: as listas voltam ao começo e as contas são refeitas. */
    private void fresh() {
        list.jump(0);
        side.jump(0);
        made = 0;
    }

    private Trip shown() { return page == Page.PAST ? selected : FishKeeper.now(); }

    // ---- as contas, uma vez por segundo

    private void refresh() {
        long now = System.currentTimeMillis();
        if (now - made < 1000 && (madeAt == FishKeeper.BOOK.changes() || now - made < 250)) return;
        made = now;
        madeAt = FishKeeper.BOOK.changes();
        Visits.Rates rates = FishKeeper.rates();
        each.clear();
        past = List.of();
        if (page == Page.PAST) {
            past = book().trips.stream().filter(t -> t.end > 0).toList().reversed();
            for (Trip t : past) each.put(t, FishTrips.money(t, rates));
            if (!past.contains(selected)) selected = past.isEmpty() ? null : past.getFirst();
        }
        sides = page == Page.COMPARE ? FishTrips.compare(book().trips, name(by), rates) : List.of();
        Trip t = shown();
        money = t == null ? null : FishTrips.money(t, rates);
        goods = t == null ? List.of() : goods(t, money, rates);
        stretches = t == null || t.legs.size() < 2 ? List.of() : t.legs.stream().map(l -> new Stretch(l.where + ", " + name(By.FLUID).apply(l).toLowerCase(Locale.ROOT),
                name(By.ROD).apply(l) + ", " + name(By.BAIT).apply(l) + ", " + SkyTime.span(l.time), hour(FishTrips.money(List.of(l), List.of(), rates)))).toList();
    }

    private List<Good> goods(Trip t, Money m, Visits.Rates rates) {
        Map<String, Long> items = new TreeMap<>(), shared = new TreeMap<>(), baits = new TreeMap<>();
        for (Leg l : t.legs) {
            l.items.forEach((id, n) -> items.merge(id, n, Long::sum));
            l.shared.forEach((id, n) -> shared.merge(id, n, Long::sum));
            l.baits.forEach((id, n) -> baits.merge(id, n, Long::sum));
        }
        List<Good> all = new ArrayList<>();
        m.lines().forEach((id, value) -> {
            long from = shared.getOrDefault(id, 0L);
            all.add(good(id, items.getOrDefault(id, 0L), from > 0 ? ", " + from + t(" de loot share", " from loot share") : "", coins(value), Kit.TEXT));
        });
        for (String id : m.missing()) all.add(good(id, items.getOrDefault(id, baits.getOrDefault(id, 0L)), "", t("sem preço", "no price"), Kit.FAINT));
        baits.forEach((id, n) -> {
            if (!m.missing().contains(id)) all.add(good(id, n, t(" gastas", " used"), "-" + coins(rates.buy(id, n)), Kit.WARN));
        });
        return all;
    }

    private Good good(String id, long n, String note, String value, int color) {
        ItemStack icon = icons.computeIfAbsent(id, i -> ItemDrawer.catalog() == null || ItemDrawer.catalog().get(i) == null ? ItemStack.EMPTY : ItemDrawer.of(i));
        return new Good(ItemDrawer.name(id), Words.whole(n) + note, value, color, icon);
    }

    private static Function<Leg, String> name(By by) {
        return switch (by) {
            case FLUID -> l -> l.lava ? "Lava" : t("Água", "Water");
            case ISLAND -> l -> l.where;
            case ROD -> l -> l.rod.isEmpty() ? t("Outra vara", "Another rod") : ItemDrawer.name(l.rod);
            case BAIT -> l -> l.bait.isEmpty() ? l.unsure ? t("Isca não vista", "Bait not seen") : t("Sem isca", "No bait") : ItemDrawer.name(l.bait);
        };
    }

    private static String coins(double value) { return Double.isNaN(value) ? "?" : SkyTime.number(value); }

    private static String hour(Money m) {
        double h = m.hour(m.margin());
        return Double.isNaN(h) ? t("Medindo ritmo", "Measuring pace") : coins(h) + t(" por hora", " per hour");
    }

    private static int sign(double value) { return value >= 0 ? GOOD : Kit.WARN; }

    private static int tint(String rarity) { return 0xFF000000 | Rarity.soft(rarity); }

    private static String percent(double part) { return String.format(Locale.ROOT, "%.1f%%", part * 100); }

    // ---- a janela

    @Override
    protected void paint() {
        k.box(0, 0, w, h, Kit.SCRIM);
        float margin = h < 360 ? 8 : 16;
        float wide = Math.min(w - margin * 2, 680), tall = Math.min(h - margin * 2, 430);
        float x = (float) Math.floor((w - wide) / 2), y = (float) Math.floor((h - tall) / 2) + (1 - ease("open", 1, 0)) * 8;
        k.window(x, y, wide, tall, Kit.GLASS, 1);
        k.text(t("Pesca", "Fishing"), x + PAD, y + 11, Kit.TEXT, 12.5F, true);
        boolean over = hit("close", x + wide - 28, y + 12, 18, 18, Zone.TOP, this::onClose);
        k.glyph(Glyph.CROSS, x + wide - 19, y + 21, over ? Kit.TEXT : Kit.FAINT);
        ring("close", x + wide - 28, y + 12, 18, 18);
        String[] ids = new String[Page.values().length];
        for (Page p : Page.values()) ids[p.ordinal()] = id(p);
        float tabs = Math.min(430, wide - 120);
        chooser(ids, new String[] {t("Agora", "Now"), t("Criaturas", "Creatures"), t("Troféus", "Trophies"), t("Comparar", "Compare"), t("Histórico", "History")}, page.ordinal(), -1, x + wide - 36 - tabs, y + 12, tabs, Zone.TOP,
                n -> go(Page.values()[n]));
        float top = y + 42, room = tall - 49;
        if (!FishKeeper.BOOK.ready()) {
            k.text(t("Lendo a sua pesca", "Reading your fishing"), x + PAD, top + 12, Kit.SOFT, 9.5F, false);
            return;
        }
        refresh();
        switch (page) {
            case NOW -> now(x, top, wide, room);
            case CREATURES -> creatures(x, top, wide, room);
            case TROPHIES -> trophies(x, top, wide, room);
            case COMPARE -> compare(x, top, wide, room);
            case PAST -> past(x, top, wide, room);
        }
    }

    // ---- peças

    private void right(String text, float end, float y, int color, float size, boolean bold) { k.text(text, end - k.width(text, size, bold), y, color, size, bold); }

    /** Um nome e um valor na mesma linha. */
    private float pair(String name, String value, int color, float x, float y, float w) {
        String shown = k.fit(value, w * 0.62F, 8.5F, false);
        float wide = k.width(shown, 8.5F, false);
        k.text(shown, x + w - wide, y, color, 8.5F, false);
        k.label(name, x, y, w - wide - 10, Kit.SOFT, 8.5F, false);
        return y + 14;
    }

    private float head(String text, float x, float y) {
        k.text(text, x, y, Kit.TEXT, 9.5F, true);
        return y + 16;
    }

    private void track(float x, float y, float w, double part, int color) {
        k.plate(x, y, w, 3, Kit.CONTROL);
        if (part > 0) k.plate(x, y, (float) Math.max(3, w * Math.min(1, part)), 3, color);
    }

    /** Duas linhas de texto à esquerda e um valor à direita. */
    private void line(String name, int tint, String note, String value, int color, float x, float y, float w) {
        float wide = k.width(value, 9, false);
        k.label(name, x, y, w - wide - 10, tint, 9, false);
        k.label(note, x, y + 11.5F, w, Kit.FAINT, 7.5F, false);
        k.text(value, x + w - wide, y, color, 9, false);
    }

    /** A coluna escura da direita. */
    private void detail(float x, float top, float w, float room, Content content) {
        k.plate(x, top, w, room, Kit.RECESS);
        scrolling("detail", side, x, top, w, room, Kit.PANE, content);
    }

    private static float column(float wide) { return (float) Math.floor(wide * 0.42F); }

    /** Vender no mercado ou no NPC muda todas as contas. */
    private void sale(float x, float y, float w) {
        chooser(new String[] {"market", "npc"}, new String[] {t("Vender no mercado", "Sell on the market"), t("Vender no NPC", "Sell to the NPC")}, PaivaPack.config().fishingNpc ? 1 : 0, -1, x, y, w, Zone.LIST, n -> {
            PaivaPack.config().fishingNpc = n == 1;
            PaivaPack.config().save();
            made = 0;
        });
    }

    // ---- uma pescaria

    private void now(float x, float top, float wide, float room) {
        Trip t = shown();
        if (t == null || money == null) {
            k.text(t("Nenhuma pescaria agora", "No fishing trip right now"), x + PAD, top + 8, Kit.TEXT, 12.5F, true);
            k.paragraph(t("Jogue a vara e o mod começa a contar: o que você pesca, as iscas que gasta de verdade e quanto sobra por hora. Parado por três minutos, o relógio para sozinho.",
                    "Cast your rod and the mod starts counting: what you catch, the baits you really use and what is left per hour. After three idle minutes the clock stops by itself."), x + PAD, top + 28, Math.min(360, wide - 2 * PAD), Kit.SOFT, 9, false);
            return;
        }
        float detail = column(wide), w = wide - detail - 16;
        sale(x + 10, top, w - 8);
        scrolling("list", list, x + 8, top + 24, w, room - 24, Kit.GLASS, at -> haul(t, x + PAD, at + 6, w - 22, true) - at + 8);
        float left = x + wide - detail;
        detail(left, top, detail - 8, room, at -> {
            float a = sum(t, money, left + 11, at + 12, detail - 30) + 8;
            field("cost", cost, t("Outra despesa: 100k gelo", "Another expense: 100k ice"), left + 11, a, detail - 102, Zone.DETAIL, !cost.isEmpty() && FishTrips.expense(cost) == null, 40, text -> cost = text);
            button("cost:add", t("Adicionar", "Add"), left + detail - 85, a, 66, Zone.DETAIL, Tone.QUIET, this::spend);
            a += 25;
            button("end", t("Encerrar pescaria", "End this trip"), left + 11, a, detail - 30, Zone.DETAIL, Tone.PRIMARY, () -> {
                FishKeeper.end();
                selected = null;
                go(Page.PAST);
            });
            return a + 25 - at;
        });
    }

    private void spend() {
        Trip t = FishKeeper.now();
        Expense e = FishTrips.expense(cost);
        if (t == null || e == null) return;
        FishKeeper.BOOK.change(b -> t.expenses.add(e));
        cost = "";
        edit = null;
        made = 0;
    }

    private float sum(Trip t, Money m, float x, float y, float w) {
        double h = m.hour(m.margin());
        k.text(Double.isNaN(h) ? t("Medindo ritmo", "Measuring pace") : coins(h), x, y, Double.isNaN(h) ? Kit.TEXT : sign(h), Double.isNaN(h) ? 12.5F : 16, true);
        y += 20;
        if (!Double.isNaN(h)) k.text(t("por hora", "per hour"), x, y, Kit.FAINT, 8, false);
        y += Double.isNaN(h) ? 0 : 17;
        y = pair(m.partial() ? t("Margem, parcial", "Margin, partial") : t("Margem", "Margin"), coins(m.margin()), sign(m.margin()), x, y, w);
        y = pair(t("Itens", "Items"), coins(m.loot()), Kit.TEXT, x, y, w);
        if (m.coins() > 0) y = pair(t("Moedas pescadas", "Coins caught"), coins(m.coins()), Kit.GOLD, x, y, w);
        y = pair(t("Iscas", "Baits"), m.baits() > 0 ? "-" + coins(m.baits()) : t.legs.stream().anyMatch(l -> l.unsure) ? t("não vistas", "not seen") : "0", m.baits() > 0 ? Kit.WARN : Kit.TEXT, x, y, w);
        if (m.expenses() > 0) y = pair(t("Outras despesas", "Other expenses"), "-" + coins(m.expenses()), Kit.WARN, x, y, w);
        if (!m.best().isEmpty()) y = pair(t("Sem o maior drop", "Without the top drop"), Double.isNaN(h) ? coins(m.without()) : coins(m.hour(m.without())) + t(" por hora", " per hour"), Kit.TEXT, x, y, w);
        y = pair(t("Tempo pescando", "Time fishing"), SkyTime.span(m.time()), Kit.TEXT, x, y, w);
        y = pair(t("Capturas", "Catches"), Words.whole(t.catches()), Kit.TEXT, x, y, w);
        return pair(t("Arremessos", "Casts"), Words.whole(t.legs.stream().mapToInt(l -> l.casts).sum()), Kit.TEXT, x, y, w);
    }

    /** O que veio, o que se gastou e cada trecho. @param live se as despesas podem ser tiradas */
    private float haul(Trip t, float x, float y, float w, boolean live) {
        if (goods.isEmpty() && t.expenses.isEmpty()) y += k.paragraph(t("Nenhum item ainda.", "No items yet."), x, y, w, Kit.SOFT, 9, false) + 6;
        for (Good g : goods) {
            if (!g.icon.isEmpty()) item(g.icon, x + 8, y + 9, 16);
            line(g.name, Kit.TEXT, g.note, g.value, g.color, x + 24, y, w - 24);
            y += 27;
        }
        int i = 0;
        for (Expense e : List.copyOf(t.expenses)) {
            String id = "expense:" + i++;
            boolean over = live && hit(id, x - 6, y - 4, w + 12, 26, Zone.LIST, () -> {
                FishKeeper.BOOK.change(b -> t.expenses.remove(e));
                made = 0;
            });
            if (over) k.plate(x - 6, y - 4, w + 12, 26, Kit.CONTROL);
            if (live) k.glyph(Glyph.CROSS, x + 8, y + 9, over ? Kit.WARN : Kit.FAINT);
            line(e.name.isEmpty() ? t("Outra despesa", "Another expense") : e.name, Kit.TEXT, live ? t("Clique para tirar", "Click to remove") : t("despesa", "expense"), "-" + coins(e.coins), Kit.WARN, x + 24, y, w - 24);
            if (live) ring(id, x - 6, y - 4, w + 12, 26);
            y += 27;
        }
        if (stretches.isEmpty()) return y;
        y = head(t("Trechos", "Stretches"), x, y + 6);
        for (Stretch s : stretches) {
            line(s.name, Kit.TEXT, s.note, s.value, Kit.TEXT, x, y, w);
            y += 27;
        }
        return y;
    }

    // ---- criaturas

    private void creatures(float x, float top, float wide, float room) {
        Notebook book = Notes.latest();
        FishingLog log = Fishing.log();
        long now = System.currentTimeMillis();
        Map<String, Long> counts = new HashMap<>();
        if (ever) counts.putAll(book.under("sea.all."));
        else log.counts().forEach((name, n) -> counts.put(name, (long) n));
        long total = counts.values().stream().mapToLong(n -> n).sum();
        float detail = column(wide), w = wide - detail - 16;
        chooser(new String[] {"session", "ever"}, new String[] {t("Esta sessão", "This session"), t("Desde sempre", "All time")}, ever ? 1 : 0, -1, x + 10, top, w - 8, Zone.LIST, n -> {
            ever = n == 1;
            fresh();
        });
        float y = top + 28;
        float at = x + PAD + k.text(Words.whole(total), x + PAD, y, Kit.TEXT, 16, true) + 6;
        k.text(total == 1 ? t("criatura", "creature") : t("criaturas", "creatures"), at, y + 5.5F, Kit.FAINT, 8.5F, false);
        if (!ever && log.rate().time(now) > 60_000) right(SkyTime.number(log.rate().perHour(now)) + t(" por hora", " per hour"), x + w - 6, y + 5.5F, Kit.SOFT, 8.5F, false);
        y += 26;
        boolean again = !ever && total > 0;
        float rows = room - 54 - (again ? 22 : 0), from = y;
        if (total == 0) {
            k.paragraph(ever ? t("Nada contado neste perfil ainda. Cada criatura que você fisgar entra aqui, com a chance de Double Hook e a espera de cada rara.", "Nothing counted on this profile yet. Every creature you catch goes here, with your Double Hook rate and how long each rare takes.")
                    : t("Nenhuma criatura desde que o jogo abriu.", "No creatures since the game opened."), x + PAD, y, w - 22, Kit.SOFT, 9, false);
        } else {
            var sorted = counts.entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey())).toList();
            double most = sorted.getFirst().getValue();
            scrolling("list", list, x + 8, y, w, rows, Kit.GLASS, start -> {
                float a = start + 2;
                for (var e : sorted) {
                    if (a + 21 > from && a < from + rows) {
                        SeaCreatures.Creature c = Fishing.creatures().named(e.getKey());
                        int color = c == null ? Kit.TEXT : tint(c.rarity());
                        String part = percent((double) e.getValue() / total);
                        k.label(e.getKey(), x + PAD, a, w - 120, color, 9, false);
                        right(part, x + w - 6, a, Kit.FAINT, 8.5F, false);
                        right(Words.whole(e.getValue()), x + w - 48, a, Kit.TEXT, 9, false);
                        track(x + PAD, a + 13, w - 22, e.getValue() / most, color);
                    }
                    a += 21;
                }
                return a - start + 4;
            });
        }
        if (again) button("again", t("Contar de novo", "Start over"), x + 10, top + room - 19, w - 8, Zone.LIST, Tone.LINK, () -> {
            log.clear();
            Activity.forget();
            fresh();
        });
        float left = x + wide - detail;
        detail(left, top, detail - 8, room, start -> {
            float a = level(left + 11, start + 12, detail - 30);
            a = rares(book, now, left + 11, a, detail - 30);
            return records(book, total, left + 11, a, detail - 30) - start + 8;
        });
    }

    /** O nível, o que falta e em quanto tempo. */
    private float level(float x, float y, float w) {
        SkillLog.Pace p = Activity.pace("Fishing", PaivaPack.config().fishingGoal);
        if (p == null || p.level() < 0) {
            y = head(t("Nível de Fishing", "Fishing level"), x, y);
            return y + k.paragraph(t("Aparece depois da primeira captura com XP.", "Shows up after your first catch with XP."), x, y, w, Kit.FAINT, 8.5F, false) + 10;
        }
        k.text("Fishing " + p.level(), x, y, Kit.TEXT, 12.5F, true);
        if (p.part() >= 0) right(percent(Math.floor(p.part() * 1000) / 1000), x + w, y + 3, Kit.SOFT, 9, false);
        y += 19;
        if (p.part() >= 0) {
            track(x, y, w, p.part(), Kit.VIOLET);
            y += 10;
        }
        if (p.hour() > 0) y = pair(t("XP por hora", "XP per hour"), SkyTime.number(p.hour()), Kit.TEXT, x, y, w);
        if (p.need() > 0) y = pair(t("Faltam", "Left"), SkyTime.number(p.need() - p.now()), Kit.TEXT, x, y, w);
        if (p.next() >= 0) y = pair(t("Até o ", "To ") + (p.level() + 1), SkyTime.clock(p.next()), GOOD, x, y, w);
        if (p.goalIn() >= 0 && p.goal() > p.level() + 1) y = pair(t("Até o ", "To ") + p.goal(), SkyTime.clock(p.goalIn()), Kit.TEXT, x, y, w);
        return y + 10;
    }

    private float rares(Notebook book, long now, float x, float y, float w) {
        List<SeaRecords.Rare> all = ever ? SeaRecords.seen(book, Fishing.creatures()) : SeaRecords.here(book, Fishing.creatures(), SkyBlock.area(), now);
        if (all.isEmpty()) return y;
        y = head(ever ? t("Raras que já vieram", "Rares you have caught") : t("Raras desta ilha", "Rares on this island"), x, y);
        for (SeaRecords.Rare r : all) {
            boolean late = r.average() > 0 && r.since() > r.average();
            String note = r.count() == 0 ? t("ainda não veio", "not yet") : r.count() + (r.count() == 1 ? t(" vez", " time") : t(" vezes", " times")) + t(", uma a cada ", ", one in ") + Words.whole(r.average())
                    + (r.when() > 0 ? t(", última há ", ", last ") + SkyTime.span(now - r.when()) + t("", " ago") : "");
            line(r.name(), tint(r.rarity()), note, since(r), late ? Kit.GOLD : Kit.TEXT, x, y, w);
            y += 26;
        }
        return y + 6;
    }

    private static String since(SeaRecords.Rare r) {
        String n = Words.whole(r.since()) + (r.since() == 1 ? t(" criatura", " creature") : t(" criaturas", " creatures"));
        return r.count() == 0 ? n : t("há ", "") + n + t("", " ago");
    }

    private float records(Notebook book, long total, float x, float y, float w) {
        if (total == 0) return y;
        y = head(t("Números", "Numbers"), x, y);
        y = pair("Double Hook", percent(ever ? SeaRecords.doubles(book) : Fishing.log().doubles()), Kit.TEXT, x, y, w);
        if (!ever) return y;
        for (String kind : new String[] {"GOOD", "GREAT", "OUTSTANDING"}) if (book.has("treasure." + kind)) y = pair(ItemNames.of(kind.toLowerCase(Locale.ROOT)) + " Catch", Words.whole(book.get("treasure." + kind)), Kit.TEXT, x, y, w);
        if (book.has("sea.cocoons")) y = pair(t("Casulos", "Cocoons"), Words.whole(book.get("sea.cocoons")), Kit.TEXT, x, y, w);
        if (book.has("festival.best")) y = pair(t("Recorde do festival", "Festival best"), Words.whole(book.get("festival.best")), Kit.GOLD, x, y, w);
        return y;
    }

    // ---- troféus

    private void trophies(float x, float top, float wide, float room) {
        Notebook book = Notes.latest();
        List<TrophyBook.Fish> all = TrophyBook.all(frogs);
        int diamonds = all.size() - TrophyBook.missing(book, frogs, "DIAMOND").size(), golds = all.size() - TrophyBook.missing(book, frogs, "GOLD").size();
        chooser(new String[] {"fish", "frogs"}, new String[] {t("Peixes da lava", "Lava fish"), t("Sapos do Atoll", "Atoll frogs")}, frogs ? 1 : 0, -1, x + 10, top, 210, Zone.LIST, n -> {
            frogs = n == 1;
            fresh();
        });
        float left = x + PAD, w = wide - 2 * PAD, end = left + w;
        String diamond = diamonds + "/" + all.size() + t(" diamante", " diamond"), gold = golds + "/" + all.size() + t(" ouro", " gold");
        right(diamond, end, top + 4.5F, TINTS[3], 9, true);
        right(gold, end - k.width(diamond, 9, true) - 14, top + 4.5F, TINTS[2], 9, true);
        String[] tiers = {"Bronze", t("Prata", "Silver"), t("Ouro", "Gold"), t("Diamante", "Diamond")};
        float cell = 52;
        for (int i = 0; i < 4; i++) right(tiers[i], end - (3 - i) * cell, top + 27, TINTS[i], 8, false);
        float from = top + 41, rows = room - 41 - 18;
        scrolling("list", list, x + 8, from, wide - 16, rows, Kit.GLASS, start -> {
            float a = start + 3;
            for (TrophyBook.Fish f : all) {
                trophy(book, f, left, a, w, cell);
                a += 36;
            }
            return a - start;
        });
        k.label(frogs ? t("Para acertar os números, abra o menu da Ribery e o /pity.", "To get the numbers right, open Ribery's menu and /pity.") : t("Para acertar os números, abra o menu do Odger e o /pity.", "To get the numbers right, open Odger's menu and /pity."),
                left, top + room - 12, w, Kit.FAINT, 8, false);
    }

    private void trophy(Notebook book, TrophyBook.Fish f, float x, float y, float w, float cell) {
        long[] n = TrophyBook.counts(book, f);
        TrophyBook.Pity next = TrophyBook.next(book, f);
        k.label(f.name(), x, y, w - 4 * cell - 10, tint(RANKS[f.rank()]), 9.5F, false);
        for (int i = 0; i < 4; i++) right(n[i] == 0 ? "-" : Words.whole(n[i]), x + w - (3 - i) * cell, y, n[i] == 0 ? Kit.FAINT : TINTS[i], 9.5F, false);
        String left = next == null ? t("completo", "complete") : (next.tier().equals("GOLD") ? t("ouro garantido em ", "gold guaranteed in ") : t("diamante garantido em ", "diamond guaranteed in ")) + next.left();
        right(left, x + w, y + 13, next == null ? GOOD : Kit.FAINT, 8, false);
        k.label(f.where(), x, y + 13, w - k.width(left, 8, false) - 14, Kit.FAINT, 8, false);
        if (next == null) track(x, y + 26, w, 1, TINTS[3]);
        else track(x, y + 26, w, (double) next.now() / next.most(), next.tier().equals("GOLD") ? TINTS[2] : TINTS[3]);
    }

    // ---- comparar

    private void compare(float x, float top, float wide, float room) {
        String[] ids = new String[By.values().length];
        for (By b : By.values()) ids[b.ordinal()] = "by:" + b.name().toLowerCase(Locale.ROOT);
        chooser(ids, new String[] {t("Água ou lava", "Water or lava"), t("Ilha", "Island"), t("Vara", "Rod"), t("Isca", "Bait")}, by.ordinal(), -1, x + 10, top, Math.min(330, wide - 20), Zone.LIST, n -> {
            by = By.values()[n];
            fresh();
        });
        float left = x + PAD, w = wide - 2 * PAD;
        if (sides.isEmpty()) {
            k.paragraph(t("Ainda não há pescaria para comparar.", "No fishing trips to compare yet."), left, top + 32, w, Kit.SOFT, 9, false);
            return;
        }
        double most = sides.stream().mapToDouble(o -> o.money().hour(o.money().margin())).filter(v -> v > 0).max().orElse(1);
        scrolling("list", list, x + 8, top + 24, wide - 16, room - 24, Kit.GLASS, start -> {
            float a = start + 8;
            for (Side o : sides) {
                Money m = o.money();
                double h = m.hour(m.margin());
                String note = SkyTime.span(m.time()) + ", " + (o.catches() == 1 ? t("1 captura", "1 catch") : o.catches() + t(" capturas", " catches")) + t(", iscas ", ", baits ") + coins(m.baits()) + (m.partial() ? t(", conta parcial", ", partial") : "");
                String without = Double.isNaN(h) || m.best().isEmpty() ? "" : t("sem o maior drop, ", "without the top drop, ") + coins(m.hour(m.without()));
                line(o.name(), Kit.TEXT, k.fit(note, w - k.width(without, 7.5F, false) - 12, 7.5F, false), hour(m), Double.isNaN(h) ? Kit.FAINT : sign(h), left, a, w);
                right(without, left + w, a + 11.5F, Kit.FAINT, 7.5F, false);
                track(left, a + 24, w, Double.isNaN(h) ? 0 : Math.max(0, h / most), Kit.VIOLET);
                a += 37;
            }
            return a - start;
        });
    }

    // ---- as de antes

    private void past(float x, float top, float wide, float room) {
        if (past.isEmpty()) {
            k.text(t("Nenhuma pescaria encerrada", "No finished trips"), x + PAD, top + 8, Kit.TEXT, 12.5F, true);
            k.paragraph(t("Quando terminar de pescar, clique em Encerrar pescaria e ela fica guardada aqui.", "When you are done fishing, click End this trip and it is kept here."), x + PAD, top + 28, Math.min(360, wide - 2 * PAD), Kit.SOFT, 9, false);
            return;
        }
        float detail = column(wide), w = wide - detail - 16, from = top + 24, rows = room - 24;
        sale(x + 10, top, w - 8);
        scrolling("list", list, x + 8, from, w, rows, Kit.GLASS, at -> {
            for (int i = 0; i < past.size(); i++) row(past.get(i), "trip:" + i, x + 8, at + i * 31, w - 6);
            follow(list, at, rows, Zone.LIST);
            return past.size() * 31 + 4;
        });
        Trip t = selected;
        float left = x + wide - detail;
        if (t != null && money != null) detail(left, top, detail - 8, room, at -> {
            float a = sum(t, money, left + 11, at + 12, detail - 30);
            return haul(t, left + 11, head(t("O que veio", "What you got"), left + 11, a + 8) + 2, detail - 30, false) - at + 8;
        });
    }

    private void row(Trip t, String id, float x, float y, float w) {
        Money m = each.get(t);
        if (m == null) return;
        boolean active = t == selected;
        boolean over = hit(id, x, y, w, 30, Zone.LIST, () -> {
            selected = t;
            side.jump(0);
            made = 0;
        });
        k.plate(x, y, w, 30, Kit.faded(Kit.SELECTED, active ? 1 : over ? 0.55F : 0));
        if (active) k.plate(x, y + 9, 2, 12, Kit.ACCENT);
        ring(id, x + 2, y + 2, w - 4, 26);
        String value = coins(m.margin()), pace = hour(m);
        k.label(String.join(", ", t.legs.stream().map(l -> l.where).distinct().toList()), x + 10, y + 5.5F, w - 30 - k.width(value, 9.5F, false), Kit.TEXT, 9.5F, false);
        k.label(DAY.format(Instant.ofEpochMilli(t.start).atZone(ZoneId.systemDefault())) + ", " + SkyTime.span(m.time()), x + 10, y + 18, w - 30 - k.width(pace, 8, false), Kit.FAINT, 8, false);
        right(value, x + w - 10, y + 5.5F, sign(m.margin()), 9.5F, false);
        right(pace, x + w - 10, y + 18, Kit.FAINT, 8, false);
    }

    // ---- teclado

    @Override
    protected Scroller main() { return list; }

    @Override
    public boolean keyPressed(KeyEvent event) {
        boolean enter = event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER;
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) onClose();
        else if (event.key() == GLFW.GLFW_KEY_TAB) tab();
        else if (edit != null && enter) spend();
        else if (edit != null && event.key() != GLFW.GLFW_KEY_UP && event.key() != GLFW.GLFW_KEY_DOWN) return write(edit.input(), event);
        else return control(event);
        return true;
    }
}
