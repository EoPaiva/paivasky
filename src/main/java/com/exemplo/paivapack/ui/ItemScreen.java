package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Wiki;
import com.exemplo.paivapack.core.Catalog;
import com.exemplo.paivapack.core.Cofl;
import com.exemplo.paivapack.core.Cofl.Point;
import com.exemplo.paivapack.core.Cofl.Span;
import com.exemplo.paivapack.core.Ease;
import com.exemplo.paivapack.core.ItemNames;
import com.exemplo.paivapack.core.PriceWatch;
import com.exemplo.paivapack.core.Goal;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.RawCost;
import com.exemplo.paivapack.core.Rarity;
import com.exemplo.paivapack.core.SeasonPrice;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.inventory.CoflPrices;
import com.exemplo.paivapack.inventory.CoflPrices.Answer;
import com.exemplo.paivapack.inventory.CoflPrices.State;
import com.exemplo.paivapack.inventory.Crafting;
import com.exemplo.paivapack.inventory.Goals;
import com.exemplo.paivapack.inventory.ItemDrawer;
import com.exemplo.paivapack.inventory.Market;
import com.exemplo.paivapack.inventory.PriceAlerts;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/** Todos os itens do SkyBlock em uma busca só e, ao abrir um, o preço ao longo do tempo, a receita e os leilões mais baratos. */
public final class ItemScreen extends InkScreen {
    private enum Group {
        ALL(Set.of()), WEAPONS(Set.of("SWORD", "BOW", "LONGSWORD", "WAND", "ARROW", "ARROW_POISON", "GAUNTLET", "DEPLOYABLE")),
        ARMOR(Set.of("HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS")), EQUIPMENT(Set.of("NECKLACE", "CLOAK", "BELT", "GLOVES", "BRACELET")),
        ACCESSORIES(Set.of("ACCESSORY")), TOOLS(Set.of("AXE", "PICKAXE", "DRILL", "HOE", "SPADE", "SHEARS", "FISHING_ROD", "FISHING_WEAPON", "BAIT", "ROD_PART", "VACUUM", "LASSO", "CHISEL")),
        UPGRADES(Set.of("REFORGE_STONE", "PET_ITEM", "COSMETIC", "DUNGEON_PASS", "TRAVEL_SCROLL")), REST(Set.of());

        private final Set<String> kinds;

        Group(Set<String> kinds) { this.kinds = kinds; }

        boolean has(String category) {
            if (this == ALL) return true;
            if (this != REST) return kinds.contains(category);
            for (Group g : values()) if (g.kinds.contains(category)) return false;
            return true;
        }

        String label() {
            return switch (this) {
                case ALL -> t("Tudo", "All");
                case WEAPONS -> t("Armas", "Weapons");
                case ARMOR -> t("Armaduras", "Armor");
                case EQUIPMENT -> t("Equipamento", "Equipment");
                case ACCESSORIES -> t("Acessórios", "Accessories");
                case TOOLS -> t("Ferramentas", "Tools");
                case UPGRADES -> t("Melhorias", "Upgrades");
                case REST -> t("Materiais e outros", "Materials and more");
            };
        }
    }

    private List<Point> seasonOf;
    private SeasonPrice.Best season;
    private static final int LISTED = 8;
    private static final int BARS = 72;
    private static final double MANY = 5000;
    private static Span span = Span.WEEK;
    private static Group group = Group.ALL;
    private static String query = "";

    private final Deque<String> before = new ArrayDeque<>();
    private String key;
    private ItemStack held = ItemStack.EMPTY;
    private List<Catalog.Entry> found;
    private Catalog foundIn;
    private boolean started;

    private List<Point> drawn;
    private float drawnWidth;
    private float[] heights = {};
    private double low;
    private double high;
    private double[] sold = {};
    private long changed = System.nanoTime();

    /** @param key o código de preço de um item, ou nulo para a lista toda */
    public ItemScreen(Screen parent, String key, ItemStack held) {
        super("PaivaSky", parent);
        this.key = key;
        this.held = held;
    }

    /** O item que melhor combina com o que se escreveu; sem nenhum, a lista abre com a busca feita. */
    public static ItemScreen search(String text) {
        query = text;
        group = Group.ALL;
        Catalog all = ItemDrawer.catalog();
        List<Catalog.Entry> best = all == null ? List.of() : all.find(text);
        return new ItemScreen(null, best.isEmpty() || !Cofl.known(best.getFirst().id()) ? null : best.getFirst().id(), ItemStack.EMPTY);
    }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        if (key == null) list(margin, top, tall);
        else one(margin, top, tall, wide);
    }

    // ---- a lista

    private void list(float margin, float top, boolean tall) {
        if (!started) {
            started = true;
            focus(query, 40, done -> { });
        }
        float base = top;
        title(tall ? Style.HEADLINE : Style.HEADLINE_SMALL, t("Itens", "Items"), margin, base, Colors.WHITE);
        float fieldW = Math.min(360 * s, w * 0.34F);
        field("find", query, t("Buscar item", "Search items"), w - margin - fieldW, base - 23 * s, fieldW, 40, this::pick);
        float x = margin;
        float y = base + (tall ? 46 : 34) * s;
        for (Group k : Group.values()) {
            float wide = Style.BODY.at(s).width(k.label());
            if (x + wide > w - margin) {
                x = margin;
                y += 28 * s;
            }
            x = word("group:" + k.name(), k.label(), x, y, k == group, () -> {
                group = k;
                found = null;
                enter();
            }) + 26 * s;
        }
        Catalog all = ItemDrawer.catalog();
        float gridTop = y + 24 * s;
        float bottom = h - (tall ? 60 : 24) * s;
        if (all == null) {
            furthest = 0;
            ink.text(Style.ROW.at(s), t("Buscando a lista de itens", "Fetching the item list"), margin, gridTop + 24 * s, Colors.argb(1, Colors.DIM));
            return;
        }
        if (found == null || foundIn != all) {
            foundIn = all;
            found = new ArrayList<>(query.isBlank() ? all.entries() : all.find(query));
            found.removeIf(e -> !group.has(e.category()));
            if (query.isBlank()) found.sort(Comparator.comparing(Catalog.Entry::name));
        }
        if (found.isEmpty()) {
            furthest = 0;
            ink.text(Style.ROW.at(s), t("Nenhum item com esse nome.", "No item has that name."), margin, gridTop + 24 * s, Colors.argb(1, Colors.DIM));
            return;
        }
        float gap = 7 * s;
        float cell = 58 * s;
        float width = w - 2 * margin;
        int columns = Math.max(1, (int) ((width + gap) / (cell + gap)));
        cell = (width - (columns - 1) * gap) / columns; // a grade encosta nas duas margens
        int rows = (found.size() + columns - 1) / columns;
        float content = rows * (cell + gap) - gap;
        furthest = Math.max(0, content - (bottom - gridTop));
        window(gridTop, bottom);
        int first = (int) (scroll / (cell + gap));
        int last = Math.min(rows, first + (int) ((bottom - gridTop) / (cell + gap)) + 2);
        for (int i = first * columns; i < Math.min(found.size(), last * columns); i++) {
            Catalog.Entry e = found.get(i);
            float in = arrive((i / columns - first) * 2);
            float cx = margin + i % columns * (cell + gap);
            float cy = gridTop + i / columns * (cell + gap) - scroll + (1 - in) * 12 * s;
            boolean over = spot("item:" + e.id(), cx, cy, cell, cell, () -> open(e.id()));
            ink.fade(in);
            ink.round(cx, cy, cell, cell, 10 * s, Colors.argb(over ? 0.17 : 0.05, Colors.WHITE));
            float size = cell * 0.62F;
            item(ItemDrawer.of(e.id()), cx + (cell - size) / 2, cy + (cell - size) / 2, size, false);
            if (over) tip(List.of(e.name(), kind(e)));
        }
        noWindow();
        ink.fade(1);
        rail(w - margin + 18 * s, gridTop, bottom, content);
    }

    private static String kind(Catalog.Entry e) {
        String tier = e.tier().isEmpty() ? "Common" : ItemNames.of(e.tier());
        return e.category().isEmpty() ? tier : tier + " " + ItemNames.of(e.category());
    }

    @Override
    protected void typed(String text) {
        if (key != null) return; // é o campo do aviso de preço
        query = text;
        found = null;
        enter();
    }

    private void pick(String text) {
        if (found != null && !found.isEmpty()) open(found.getFirst().id());
    }

    private void open(String id) {
        if (!Cofl.known(id)) return;
        if (key != null) before.push(key);
        key = id;
        held = ItemStack.EMPTY;
        input = null;
        drawn = null;
        changed = System.nanoTime();
        enter();
    }

    private void back() {
        key = before.isEmpty() ? null : before.pop();
        held = ItemStack.EMPTY;
        found = null;
        started = false;
        drawn = null;
        changed = System.nanoTime();
        enter();
    }

    // ---- um item

    private void one(float margin, float top, boolean tall, boolean wide) {
        Type body = Style.BODY.at(s);
        mark(t("Itens e preços", "Items and prices"), margin, top);
        String all = before.isEmpty() ? t("Todos os itens", "All items") : t("Voltar", "Back");
        word("back", all, w - margin - body.width(all), top, false, this::back);
        float left = (wide ? 340 : 250) * s;
        float bottom = h - (tall ? 72 : 52) * s;
        Prices prices = Market.prices();
        boolean bazaar = prices != null && prices.bazaar(key);
        facts(margin, top + (tall ? 50 : 22) * s, left, bottom, prices, bazaar, tall);
        float x = margin + left + (wide ? 84 : 40) * s;
        history(x, top + (tall ? 50 : 22) * s, w - margin - x, bottom, bazaar, tall);
        Type small = Style.LABEL.at(s);
        String credit = t("Preços: SkyCofl", "Prices: SkyCofl");
        float y = h - (tall ? 40 : 26) * s;
        boolean over = spot("credit", margin - 4 * s, y - 18 * s, small.width(credit) + 8 * s, 26 * s, () -> link(Cofl.page(key)));
        ink.text(small, credit, margin, y, Colors.argb(1, over ? Colors.WHITE : 0x7C7C7C));
        if (ItemDrawer.catalog() == null || ItemDrawer.catalog().get(key) == null) return;
        String wiki = t("Abrir a wiki", "Open the wiki");
        float wx = margin + small.width(credit) + 28 * s;
        boolean on = spot("wiki", wx - 4 * s, y - 18 * s, small.width(wiki) + 8 * s, 26 * s, () -> link(Wiki.page(ItemDrawer.name(key))));
        ink.text(small, wiki, wx, y, Colors.argb(1, on ? Colors.WHITE : 0x7C7C7C));
        float end = w - margin;
        boolean plans = PaivaPack.config().craftGoals && Crafting.crafted(key);
        String plan = t("Montar", "Plan it");
        float width = pillWidth(plan);
        if (plans) end -= width + 14 * s;
        if (PaivaPack.config().coinGoals && prices != null && prices.buy(key) > 0) {
            boolean set = Goals.has(key);
            String goal = t("Meta", "Goal");
            float goalWidth = pillWidth(goal);
            pill("goal", goal, end - goalWidth, y - 20 * s, goalWidth, 30 * s, set, () -> {
                if (!set) Goals.start(new Goal(key, 1));
                minecraft.gui.setScreen(parent instanceof GoalScreen ? parent : new GoalScreen(this));
            });
            end -= goalWidth + 14 * s;
        }
        if (PaivaPack.config().priceAlerts) watch(end - 14 * s, y);
        if (!plans) return;
        pill("plan", plan, w - margin - width, y - 20 * s, width, 30 * s, true, () -> {
            Crafting.start(key);
            minecraft.gui.setScreen(parent instanceof CraftScreen ? parent : new CraftScreen(this));
        });
    }

    /** O campo do aviso de preço, ou o aviso já marcado, encostado à esquerda de {@code right}. */
    private void watch(float right, float y) {
        PriceWatch set = PriceAlerts.of(key);
        if (set != null) {
            String text = t("Aviso em ", "Alert at ") + Prices.format(set.price);
            String off = t("Tirar", "Remove");
            float width = pillWidth(off);
            pill("unwatch", off, right - width, y - 20 * s, width, 30 * s, false, () -> PriceAlerts.remove(key));
            Type small = Style.LABEL.at(s);
            ink.text(small, text, right - width - 14 * s - small.width(text), y, Colors.argb(1, Colors.READY));
            return;
        }
        float width = 190 * s;
        field("watch", "", t("Avisar no preço: 450m", "Alert at price: 450m"), right - width, y - 23 * s, width, 14, written -> {
            Catalog.Entry e = ItemDrawer.catalog().get(key);
            if (!written.isBlank()) PriceAlerts.add(key, e.name(), written);
        });
    }

    private void facts(float x, float y, float width, float bottom, Prices prices, boolean bazaar, boolean tall) {
        Catalog all = ItemDrawer.catalog();
        Catalog.Entry e = all == null ? null : all.get(key);
        String tier = e != null ? e.tier() : key.startsWith("PET-") ? key.substring(key.lastIndexOf('-') + 1) : "";
        float icon = (tall ? 72 : 48) * s;
        ItemStack stack = held.isEmpty() ? ItemDrawer.of(key) : held;
        item(stack, x, y, icon, false);
        if (!held.isEmpty() && over(x, y, icon, icon)) tip(held);
        y += icon + 34 * s;
        Type big = Style.HEADLINE.at(s);
        for (String l : big.wrap(name(e), width)) {
            ink.text(big, l, x, y, Colors.argb(1, Rarity.soft(tier)));
            y += 32 * s;
        }
        if (e != null) ink.text(Style.DETAIL.at(s), kind(e), x, y - 6 * s, Colors.argb(1, Colors.DIM));
        y += 18 * s;
        double npc = e == null ? 0 : e.npc();
        if (bazaar) {
            Cofl.Bazaar b = CoflPrices.ask(Cofl.bazaar(key), Cofl::readBazaar).value();
            double buy = prices.buy(key);
            double sell = prices.of(key);
            y = row(t("Comprar na hora", "Instant buy"), Prices.format(buy), Colors.WHITE, x, y, width);
            y = row(t("Vender na hora", "Instant sell"), Prices.format(sell), Colors.WHITE, x, y, width);
            if (buy > 0 && sell > 0) y = row(t("Diferença", "Margin"), Prices.format(buy - sell) + "  " + percent((buy - sell) / buy), Colors.WHITE, x, y, width);
            if (b != null) {
                y = row(t("Comprados por semana", "Bought per week"), Prices.format(b.buyWeek()), Colors.WHITE, x, y, width);
                y = row(t("Vendidos por semana", "Sold per week"), Prices.format(b.sellWeek()), Colors.WHITE, x, y, width);
            }
        } else {
            Cofl.Summary sum = CoflPrices.ask(Cofl.summary(key), Cofl::readSummary).value();
            double now = prices == null ? 0 : prices.of(key);
            if (now > 0) y = row(t("Menor leilão", "Lowest BIN"), Prices.format(now), Colors.WHITE, x, y, width);
            if (sum != null && sum.median() > 0) {
                y = row(t("Mediana", "Median"), Prices.format(sum.median()), Colors.WHITE, x, y, width);
                y = row(t("Vendas por dia", "Sales per day"), few(sum.perDay()), Colors.WHITE, x, y, width);
            }
        }
        double usual = prices == null ? 0 : prices.average(key);
        if (usual > 0) y = row(t("Média 3 dias", "3-day average"), Prices.format(usual), Colors.WHITE, x, y, width);
        if (npc > 0) y = row("NPC", Prices.format(npc), Colors.WHITE, x, y, width);
        if (e != null && e.motes() > 0) y = row("Motes", Prices.format(e.motes()), Rarity.soft("MYTHIC"), x, y, width);
        y = season(x, y, width);
        if (e != null) recipe(x, y + 20 * s, width, bottom, prices);
    }

    private void recipe(float x, float y, float width, float bottom, Prices prices) {
        Cofl.Recipe r = CoflPrices.ask(Cofl.recipe(key), Cofl::readRecipe).value();
        if (r == null) return;
        float gap = 6 * s;
        boolean beside = width > 300 * s; // o custo fica ao lado, ou embaixo quando a coluna é estreita
        float cell = Math.min(54 * s, (bottom - y - (beside ? 40 : 84) * s - 2 * gap) / 3);
        if (cell < 24 * s) return;
        ink.text(Style.ROW.at(s), t("Receita", "Recipe"), x, y + 18 * s, 0xFFFFFFFF);
        y += 34 * s;
        for (int i = 0; i < 9; i++) {
            Cofl.Part p = r.cells().get(i);
            float cx = x + i % 3 * (cell + gap);
            float cy = y + i / 3 * (cell + gap);
            boolean over = p != null && spot("part:" + i, cx, cy, cell, cell, () -> open(p.id()));
            ink.round(cx, cy, cell, cell, 9 * s, Colors.argb(over ? 0.17 : p == null ? 0.035 : 0.07, Colors.WHITE));
            if (p == null) continue;
            ItemStack stack = ItemDrawer.of(p.id()).copy();
            stack.setCount(Math.min(p.count(), 99));
            float size = cell * 0.64F;
            item(stack, cx + (cell - size) / 2, cy + (cell - size) / 2, size, true);
            if (over) {
                double each = prices == null ? 0 : prices.buy(p.id());
                tip(each > 0 ? List.of(p.count() + "x " + ItemDrawer.name(p.id()), Prices.format(each * p.count())) : List.of(p.count() + "x " + ItemDrawer.name(p.id())));
            }
        }
        if (prices == null) return;
        RawCost.Cost craft = Market.costs().of(key); // a mesma conta da descrição do item
        if (craft == null) return;
        double cost = craft.coins();
        int missing = craft.unknown();
        double now = prices.buy(key);
        float tx = beside ? x + 3 * (cell + gap) + 14 * s : x;
        if (!beside) y += 3 * (cell + gap) - 4 * s;
        ink.text(Style.LABEL.at(s), t("Fabricar custa", "Crafting costs"), tx, y + 16 * s, Colors.argb(1, Colors.DIM));
        ink.text(Style.HEADLINE.at(s), Prices.format(cost), beside ? tx : x + width - Style.HEADLINE.at(s).width(Prices.format(cost)), y + (beside ? 46 : 20) * s, 0xFFFFFFFF);
        Type small = Style.LABEL.at(s);
        String note = missing > 0 ? t("faltou o preço de " + missing, missing + " without a price")
                : now <= 0 ? "" : cost < now ? Prices.format(now - cost) + t(" a menos", " less") : Prices.format(cost - now) + t(" a mais", " more");
        ink.text(small, small.fit(note, x + width - tx), tx, y + (beside ? 68 : 38) * s, Colors.argb(1, missing == 0 && cost < now ? Colors.READY : Colors.DIM));
    }

    private float row(String label, String value, int color, float x, float y, float width) {
        Type name = Style.BODY.at(s);
        Type number = Style.VALUE.at(s);
        float room = number.width(value);
        ink.text(name, name.fit(label, width - room - 14 * s), x, y + 18 * s, Colors.argb(1, 0xA8A8A8));
        ink.text(number, value, x + width - room, y + 18 * s, Colors.argb(1, color));
        return y + 28 * s;
    }

    private String name(Catalog.Entry e) {
        if (e != null) return e.name();
        if (key.startsWith("PET-")) return ItemNames.of(key.substring(4, key.lastIndexOf('-')));
        return ItemNames.item(key);
    }

    private static String few(double n) { return n < 10 ? String.format(Locale.ROOT, "%.1f", n) : Prices.format(n); }

    private static String percent(double part) { return String.format(Locale.ROOT, Math.abs(part) < 0.1 ? "%.1f%%" : "%.0f%%", part * 100); }

    /** Quando ele costuma ficar mais barato; nada quando o preço não segue o calendário. */
    private float season(float x, float y, float width) {
        if (!PaivaPack.config().buySeason) return y;
        Answer<List<Point>> answer = CoflPrices.ask(Cofl.history(key, Span.ALL), Cofl::readHistory);
        if (answer.value() != seasonOf) {
            seasonOf = answer.value();
            season = seasonOf == null ? null : SeasonPrice.of(seasonOf);
        }
        if (season == null) return y;
        long now = System.currentTimeMillis();
        long in = SkyTime.monthIn(season.cheap(), now);
        float from = y;
        y = row(t("Mais barato em", "Cheapest in"), SkyTime.monthName(season.cheap()).replaceAll(" \\(.*", "") + "  -" + percent(1 - season.low()), Colors.READY, x, y, width);
        y = row(t("Essa época", "That season"), in == 0 ? t("é agora", "is now") : t("em ", "in ") + SkyTime.clock(in), in == 0 ? Colors.READY : Colors.WHITE, x, y, width);
        if (over(x, from - 20 * s, width, y - from)) tip(List.of(t("Pelo preço de cada dia nos últimos seis meses", "From each day's price over the last six months"),
                t("Mais barato: ", "Cheapest: ") + SkyTime.monthName(season.cheap()), t("Mais caro: ", "Priciest: ") + SkyTime.monthName(season.dear()), t("Costuma repetir, mas não é garantido", "It tends to repeat, but is not guaranteed")));
        return y;
    }

    // ---- o gráfico

    private void history(float x, float top, float width, float bottom, boolean bazaar, boolean tall) {
        Answer<List<Point>> answer = CoflPrices.ask(Cofl.history(key, span), Cofl::readHistory);
        List<Point> all = answer.value();
        boolean ready = all != null && all.size() > 1;
        float at = x + 8 * s;
        for (Span k : Span.values()) {
            at = word("span:" + k.name(), k.label(), at, top + 18 * s, k == span, () -> {
                span = k;
                changed = System.nanoTime();
            }) + 24 * s;
        }
        float y = top + (tall ? 84 : 66) * s;
        if (!ready) {
            furthest = 0;
            String text = answer.state() == State.WAITING ? t("Buscando o histórico", "Fetching the history")
                    : answer.state() == State.FAILED ? t("O SkyCofl não respondeu. Tente de novo em um minuto.", "SkyCofl did not answer. Try again in a minute.")
                    : t("Este item não tem vendas nesse período.", "This item has no sales in this period.");
            ink.text(Style.ROW.at(s), text, x, y + 10 * s, Colors.argb(1, Colors.DIM));
            return;
        }
        Point last = all.getLast();
        double change = last.average() / all.getFirst().average() - 1;
        float end = ink.text(Style.HEADLINE_SMALL.at(s), Prices.format(last.average()), x, y, 0xFFFFFFFF);
        ink.text(Style.BODY.at(s), (change >= 0 ? "+" : "") + percent(change), end + 14 * s, y, Colors.argb(1, Math.abs(change) < 0.005 ? Colors.DIM : change > 0 ? Colors.READY : Colors.DANGER));
        float contentTop = y + 26 * s;
        window(contentTop, bottom);
        float cy = contentTop + 6 * s - scroll;
        float tall1 = (tall ? 340 : 190) * s;
        chart(all, x, cy, width, tall1, (tall ? 64 : 40) * s);
        cy += tall1 + (tall ? 64 : 40) * s + 74 * s;
        if (!bazaar) cy = listings(x, cy, width);
        noWindow();
        float content = cy + scroll - contentTop;
        furthest = Math.max(0, content - (bottom - contentTop));
        rail(x + width + 18 * s, contentTop, bottom, content);
    }

    /** Prepara a linha uma vez só: o desenho de cada quadro apenas repete as alturas. */
    private void shape(List<Point> all, float width) {
        if (all == drawn && width == drawnWidth) return;
        drawn = all;
        drawnWidth = width;
        low = Double.MAX_VALUE;
        high = 0;
        for (Point p : all) {
            low = Math.min(low, p.average());
            high = Math.max(high, p.average());
        }
        double pad = Math.max((high - low) * 0.08, high * 0.005);
        low = Math.max(0, low - pad);
        high += pad;
        long from = all.getFirst().time();
        double length = Math.max(1, all.getLast().time() - from);
        int columns = Math.max(2, (int) (width / Math.max(2, 2 * s)));
        heights = new float[columns + 1];
        int k = 0;
        for (int i = 0; i <= columns; i++) {
            double time = from + length * i / columns;
            while (k < all.size() - 2 && all.get(k + 1).time() < time) k++;
            Point a = all.get(k);
            Point b = all.get(k + 1);
            double part = Math.clamp((time - a.time()) / Math.max(1, b.time() - a.time()), 0, 1);
            heights[i] = (float) ((a.average() + (b.average() - a.average()) * part - low) / (high - low));
        }
        sold = new double[Math.min(BARS, all.size())];
        for (Point p : all) sold[(int) Math.min(sold.length - 1, (p.time() - from) / length * sold.length)] += p.volume();
    }

    private void chart(List<Point> all, float x, float y, float width, float height, float barsHeight) {
        Type small = Style.LABEL.at(s);
        float axis = 62 * s;
        float plot = width - axis;
        shape(all, plot);
        for (double tick : Cofl.ticks(low, high, 4)) {
            float ty = y + height - (float) ((tick - low) / (high - low)) * height;
            ink.rect(x, ty, plot, line(), Colors.argb(0.09, Colors.WHITE));
            ink.text(small, Prices.format(tick), x + plot + 12 * s, ty + 4 * s, Colors.argb(1, Colors.DIM));
        }
        float shown = Ease.expoOut(age(changed) / 0.7F) * plot;
        float step = plot / (heights.length - 1);
        float thick = Math.max(2, 2 * s);
        for (int i = 0; i < heights.length - 1 && i * step < shown; i++) {
            float a = y + height - heights[i] * height;
            float b = y + height - heights[i + 1] * height;
            float up = Math.min(a, b) - thick / 2;
            ink.rect(x + i * step, up, step, y + height - up, Colors.argb(0.07, Colors.WHITE));
            ink.rect(x + i * step, up, step, Math.abs(a - b) + thick, 0xFFFFFFFF);
        }
        ink.rect(x, y + height, plot, line(), Colors.argb(0.2, Colors.WHITE));
        dates(all, small, x, y + height + 20 * s, plot);
        float barsTop = y + height + 44 * s;
        double most = 1;
        for (double v : sold) most = Math.max(most, v);
        float slot = plot / sold.length;
        float barWidth = Math.min(24 * s, slot - 2);
        for (int i = 0; i < sold.length && i * slot < shown; i++) {
            float bar = (float) (sold[i] / most) * barsHeight;
            ink.rect(x + i * slot, barsTop + barsHeight - bar, barWidth, bar, Colors.argb(0.34, Colors.WHITE));
        }
        ink.rect(x, barsTop + barsHeight, plot, line(), Colors.argb(0.2, Colors.WHITE));
        ink.text(small, t("Vendas", "Sales"), x + plot + 12 * s, barsTop + barsHeight, Colors.argb(1, Colors.DIM));
        if (over(x, y, plot, barsTop + barsHeight - y)) point(all, x, y, plot, height, barsTop + barsHeight);
    }

    /** O ponto mais perto do mouse, com uma linha fina e os números dele. */
    private void point(List<Point> all, float x, float y, float plot, float height, float end) {
        long from = all.getFirst().time();
        double length = Math.max(1, all.getLast().time() - from);
        double time = from + (mx - x) / plot * length;
        Point near = all.getFirst();
        for (Point p : all) if (Math.abs(p.time() - time) < Math.abs(near.time() - time)) near = p;
        float px = x + (float) ((near.time() - from) / length) * plot;
        float py = y + height - (float) ((near.average() - low) / (high - low)) * height;
        ink.rect(px, y, line(), end - y, Colors.argb(0.35, Colors.WHITE));
        ink.round(px - 7 * s, py - 7 * s, 14 * s, 14 * s, 7 * s, 0xFF000000);
        ink.round(px - 5 * s, py - 5 * s, 10 * s, 10 * s, 5 * s, 0xFFFFFFFF);
        String volume = near.volume() >= MANY ? Prices.format(near.volume()) : "" + Math.round(near.volume());
        tip(List.of(Prices.format(near.average()), date(near.time(), span == Span.DAY || span == Span.WEEK ? "dd/MM HH:mm" : "dd/MM/yyyy"),
                t("Menor ", "Lowest ") + Prices.format(near.low()), t("Maior ", "Highest ") + Prices.format(near.high()), t("Vendas ", "Sales ") + volume));
    }

    private void dates(List<Point> all, Type type, float x, float y, float plot) {
        long from = all.getFirst().time();
        long length = all.getLast().time() - from;
        String format = span == Span.DAY ? "HH:mm" : span == Span.ALL ? "MM/yyyy" : "dd/MM";
        int count = plot > 700 * s ? 6 : 4;
        for (int i = 0; i < count; i++) {
            String text = date(from + length * i / (count - 1), format);
            float room = type.width(text);
            float tx = x + plot * i / (count - 1) - (i == 0 ? 0 : i == count - 1 ? room : room / 2);
            ink.text(type, text, tx, y, Colors.argb(1, Colors.DIM));
        }
    }

    private static String date(long time, String format) {
        return DateTimeFormatter.ofPattern(format).format(Instant.ofEpochSecond(time).atZone(ZoneId.systemDefault()));
    }

    private float listings(float x, float y, float width) {
        List<Cofl.Listing> all = CoflPrices.ask(Cofl.listings(key), Cofl::readListings).value();
        if (all == null || all.isEmpty()) return y;
        ink.text(Style.ROW.at(s), t("Mais baratos agora", "Cheapest now"), x, y, 0xFFFFFFFF);
        y += 16 * s;
        int columns = width > 760 * s ? 2 : 1;
        float gap = 56 * s;
        float column = (width - gap * (columns - 1)) / columns;
        int count = Math.min(LISTED, all.size());
        int rows = (count + columns - 1) / columns;
        Type name = Style.BODY.at(s);
        Type number = Style.VALUE.at(s);
        for (int i = 0; i < count; i++) {
            Cofl.Listing l = all.get(i);
            float cx = x + i / rows * (column + gap);
            float cy = y + i % rows * 28 * s;
            String coins = Prices.format(l.coins());
            float room = number.width(coins);
            ink.text(name, name.fit(l.name(), column - room - 14 * s), cx, cy + 18 * s, Colors.argb(1, Rarity.soft(l.tier())));
            ink.text(number, coins, cx + column - room, cy + 18 * s, 0xFFFFFFFF);
        }
        return y + rows * 28 * s + 12 * s;
    }

    @Override
    protected boolean key(int pressed) {
        if (key == null) return false;
        if (pressed == GLFW.GLFW_KEY_BACKSPACE) back();
        else if (pressed == GLFW.GLFW_KEY_LEFT || pressed == GLFW.GLFW_KEY_RIGHT) {
            span = Span.values()[Math.floorMod(span.ordinal() + (pressed == GLFW.GLFW_KEY_LEFT ? -1 : 1), Span.values().length)];
            changed = System.nanoTime();
        } else return false;
        return true;
    }
}
