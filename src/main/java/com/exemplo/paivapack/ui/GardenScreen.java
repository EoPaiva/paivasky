package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.core.Compost;
import com.exemplo.paivapack.core.Compost.Pick;
import com.exemplo.paivapack.core.CompostPlan;
import com.exemplo.paivapack.core.CompostPlan.Raise;
import com.exemplo.paivapack.core.Contests;
import com.exemplo.paivapack.core.Contests.Cut;
import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.GardenBook;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Visits;
import com.exemplo.paivapack.core.Visits.Cost;
import com.exemplo.paivapack.core.Visits.Offer;
import com.exemplo.paivapack.core.Visits.Part;
import com.exemplo.paivapack.core.Visits.State;
import com.exemplo.paivapack.core.Visits.Sum;
import com.exemplo.paivapack.core.Visits.Visit;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.inventory.Composters;
import com.exemplo.paivapack.inventory.ItemDrawer;
import com.exemplo.paivapack.inventory.Visitors;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.Garden;
import com.exemplo.paivapack.world.SkyBlock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/** O Garden em três páginas: quem está esperando e o que cada um custa, o Composter até a volta do jogador, e o concurso do Jacob. */
public final class GardenScreen extends InkScreen {
    public enum Page { VISITORS, COMPOSTER, CONTEST }

    private enum Sort { LEAST, RATIO, GIFT }

    private static final int[] DAYS = {0, 30, 7};
    private static final float ROW = 60;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private Page page;
    private boolean past;
    private Sort sort = Sort.LEAST;
    private int days;
    private String rarity = "";
    private String who = "";
    private String crop = "";

    /** As contas da fila e do histórico, refeitas uma vez por segundo e não a cada quadro. */
    private long made;
    private int madeAt = -1;
    private List<Offer> queue = List.of();
    private List<Cost> costs = List.of();
    private final Map<String, Cost> alone = new HashMap<>();
    private List<Visit> found = List.of();
    private Sum sum;
    private final Map<String, ItemStack> icons = new HashMap<>();

    public GardenScreen(Page page) {
        super("PaivaSky", null);
        this.page = page;
    }

    private static GardenBook book() { return Garden.BOOK.get(); }

    private void go(Page next) {
        page = next;
        stop();
        enter();
    }

    /** Deixa de escrever e refaz as contas. */
    private void stop() {
        input = null;
        typing = null;
        redo();
    }

    private void redo() { made = 0; }

    private void refresh() {
        long now = System.currentTimeMillis();
        if (now - made < 1000 && madeAt == Garden.BOOK.changes()) return;
        made = now;
        madeAt = Garden.BOOK.changes();
        List<Offer> open = Visitors.offers();
        alone.clear();
        for (Offer o : open) alone.put(o.name(), Visitors.alone(o));
        Comparator<Offer> by = switch (sort) {
            case LEAST -> Comparator.comparingDouble(o -> alone.get(o.name()).paid());
            case RATIO -> Comparator.comparingDouble(o -> last(alone.get(o.name()).each(o.coin())));
            case GIFT -> Comparator.comparingInt((Offer o) -> -o.gifts().size()).thenComparingDouble(o -> alone.get(o.name()).paid());
        };
        queue = open.stream().sorted(by.thenComparing(Offer::name)).toList();
        costs = Visitors.plan(queue);
        long from = days == 0 ? 0 : now - days * 86_400_000L;
        String name = who.toLowerCase(Locale.ROOT);
        found = book().visits.stream().filter(v -> v.when >= from && (rarity.isEmpty() || v.rarity.equals(rarity)) && v.name.toLowerCase(Locale.ROOT).contains(name))
                .sorted(Comparator.comparingLong((Visit v) -> v.when).reversed()).toList();
        sum = Visits.sum(found, v -> true);
    }

    private static double last(double value) { return Double.isNaN(value) ? Double.MAX_VALUE : value; }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        float at = w - margin;
        for (Page p : List.of(Page.CONTEST, Page.COMPOSTER, Page.VISITORS)) {
            String name = name(p);
            at -= pillWidth(name);
            pill("page:" + p.name().toLowerCase(Locale.ROOT), name, at, top - 20 * s, pillWidth(name), 28 * s, page == p, () -> go(p));
            at -= 10 * s;
        }
        float base = top + (tall ? 88 : 46) * s;
        float bottom = h - (tall ? 56 : 22) * s;
        Style big = tall ? Style.TITLE : Style.TITLE_SMALL;
        if (!Garden.BOOK.ready()) {
            title(big, t("Lendo o seu Garden", "Reading your Garden"), margin, base, Colors.WHITE);
            return;
        }
        refresh();
        title(big, name(page), margin, base, Colors.WHITE);
        float y = base + (tall ? 30 : 12) * s;
        switch (page) {
            case VISITORS -> visitors(margin, y, w - 2 * margin, bottom);
            case COMPOSTER -> composter(margin, y, w - 2 * margin, bottom);
            case CONTEST -> contest(margin, y, w - 2 * margin, bottom);
        }
    }

    private static String name(Page p) {
        return switch (p) {
            case VISITORS -> t("Visitantes", "Visitors");
            case COMPOSTER -> "Composter";
            case CONTEST -> t("Concurso", "Contest");
        };
    }

    // ---- peças

    private void right(Type type, String text, float end, float base, int color) { ink.text(type, text, end - type.width(text), base, Colors.argb(1, color)); }

    private void dim(String text, float x, float base, float width) { ink.text(Style.DETAIL.at(s), Style.DETAIL.at(s).fit(text, width), x, base, Colors.argb(1, Colors.DIM)); }

    /** Texto corrido; devolve onde ele termina. */
    private float story(String text, float x, float y, float width) {
        Type body = Style.BODY.at(s);
        for (String l : body.wrap(text, Math.min(width, 680 * s))) {
            ink.text(body, l, x, y, Colors.argb(1, Colors.DIM));
            y += 25 * s;
        }
        return y;
    }

    /** Um nome pequeno em cima de um valor; devolve a largura usada. */
    private float fact(String name, String value, float x, float y, int color) {
        Type small = Style.LABEL.at(s);
        Type number = Style.ROW.at(s);
        ink.text(small, name, x, y, Colors.argb(1, Colors.DIM));
        ink.text(number, value, x, y + 25 * s, Colors.argb(1, color));
        return Math.max(small.width(name), number.width(value)) + 36 * s;
    }

    /** Vários fatos em fila, quebrando quando a tela acaba; devolve onde terminam. */
    private float facts(List<String[]> all, float x, float y, float width) {
        float at = x;
        for (String[] f : all) {
            float need = Math.max(Style.LABEL.at(s).width(f[0]), Style.ROW.at(s).width(f[1]));
            if (at > x && at + need > x + width) {
                at = x;
                y += 54 * s;
            }
            at += fact(f[0], f[1], at, y, f.length > 2 ? Integer.parseInt(f[2]) : Colors.WHITE);
        }
        return y + 44 * s;
    }

    private static String[] of(String name, String value) { return new String[] {name, value}; }

    private static String[] of(String name, String value, int color) { return new String[] {name, value, "" + color}; }

    private static String coins(double value) { return Double.isNaN(value) ? "?" : SkyTime.number(value); }

    private ItemStack icon(String id) {
        return icons.computeIfAbsent(id, i -> ItemDrawer.catalog() == null || ItemDrawer.catalog().get(i) == null ? ItemStack.EMPTY : ItemDrawer.of(i));
    }

    private void rule(float x, float y, float width) { ink.rect(x, y, width, line(), Colors.argb(0.1, Colors.WHITE)); }

    private void end(float x, float from, float width, float bottom, float content) {
        noWindow();
        furthest = Math.max(0, content - (bottom - from));
        rail(x + width + 16 * s, from, bottom, content);
    }

    // ---- visitantes

    private void visitors(float x, float y, float width, float bottom) {
        float at = word("now", t("Esperando", "Waiting"), x, y + 18 * s, !past, () -> {
            past = false;
            enter();
        }) + 24 * s;
        word("past", t("Histórico", "History"), at, y + 18 * s, past, () -> {
            past = true;
            enter();
        });
        y += 48 * s;
        if (past) history(x, y, width, bottom);
        else waiting(x, y, width, bottom);
    }

    private void waiting(float x, float y, float width, float bottom) {
        if (queue.isEmpty()) {
            furthest = 0;
            story(t("Abra a oferta de cada visitante uma vez. O mod junta os pedidos, mostra quanto custa cada um e o que falta comprar para todos. Aceitar ou recusar é sempre com você.",
                    "Open each visitor's offer once. The mod adds up the requests, shows what each one costs and what is left to buy for everyone. Accepting or refusing is always up to you."), x, y + 14 * s, width);
            return;
        }
        double paid = costs.stream().mapToDouble(Cost::paid).sum();
        double all = costs.stream().mapToDouble(Cost::all).sum();
        Map<String, Long> coin = new java.util.TreeMap<>();
        for (Offer o : queue) if (o.coin() > 0) coin.merge(o.label(), o.coin(), Long::sum); // dois nomes no mesmo dia não viram um saldo só
        String gets = coin.isEmpty() ? t("nenhuma moeda", "no coins") : String.join(", ", coin.entrySet().stream().map(e -> SkyTime.number(e.getValue()) + " " + e.getKey()).toList());
        boolean partial = costs.stream().anyMatch(Cost::partial);
        y = facts(List.of(of(t("Falta comprar", "Left to buy"), (partial ? t("mais de ", "over ") : "") + coins(paid)), of(t("Custo com o que já é seu", "Cost with what you own"), coins(all)),
                of(t("Você recebe", "You get"), gets)), x, y + 12 * s, width);
        float at = x;
        for (Sort o : Sort.values()) {
            String name = switch (o) {
                case LEAST -> t("Menor gasto", "Least spending");
                case RATIO -> t("Melhor por moeda", "Best per coin");
                case GIFT -> t("Com recompensa especial", "With a special reward");
            };
            at = word("sort:" + o.name().toLowerCase(Locale.ROOT), name, at, y + 14 * s, sort == o, () -> {
                sort = o;
                redo();
            }) + 24 * s;
        }
        float from = y + 30 * s;
        float column = (width > 760 * s ? 140 : 100) * s;
        String label = coin.size() == 1 ? coin.keySet().iterator().next() : t("moeda", "coin");
        String[] heads = {t("Comprar", "To buy"), t("Custo", "Cost"), t("Por ", "Per ") + label};
        Type small = Style.LABEL.at(s);
        for (int i = 0; i < 3; i++) right(small, heads[i], x + width - column * (2 - i), from + 14 * s, Colors.DIM);
        from += 24 * s;
        Map<String, Double> medians = new HashMap<>();
        window(from, bottom);
        y = from - scroll;
        for (int i = 0; i < queue.size(); i++, y += ROW * s) {
            if (y + ROW * s < from || y > bottom) continue;
            Offer o = queue.get(i);
            Cost mine = costs.get(i);
            Cost one = alone.get(o.name());
            ink.fade(arrive(i));
            boolean over = spot("visitor:" + o.name(), x, y, width, ROW * s, () -> { });
            float left = width - column * 3 - 10 * s;
            ink.text(Style.ROW.at(s), Style.ROW.at(s).fit(o.name(), left), x, y + 26 * s, Colors.argb(over ? 1 : 0.92, Colors.WHITE));
            dim(needs(o.needs()), x, y + 45 * s, left);
            Type value = Style.VALUE.at(s);
            right(value, mine.paid() > 0 ? coins(mine.paid()) : mine.partial() ? "?" : t("nada", "nothing"), x + width - column * 2, y + 36 * s, mine.paid() > 0 || mine.partial() ? Colors.WHITE : Colors.READY);
            right(value, one.partial() ? "?" : coins(one.all()), x + width - column, y + 36 * s, Colors.WHITE);
            double each = one.each(o.coin());
            double usual = medians.computeIfAbsent(o.label(), l -> Visits.sum(book().visits, v -> v.label.equals(l)).median());
            right(value, Double.isNaN(each) ? (o.coin() > 0 ? "?" : t("sem ", "no ") + label) : coins(each), x + width, y + 36 * s, Double.isNaN(each) || Double.isNaN(usual) ? Colors.WHITE : each <= usual ? Colors.READY : Colors.DANGER);
            if (over) tip(about(o, mine, one, usual));
            rule(x, y + ROW * s - line(), width);
            ink.fade(1);
        }
        end(x, from, width, bottom, queue.size() * ROW * s);
    }

    private static String needs(Map<String, Integer> needs) { return String.join(", ", needs.entrySet().stream().map(e -> String.format("%,d ", e.getValue()) + e.getKey()).toList()); }

    private static List<String> about(Offer o, Cost mine, Cost one, double usual) {
        List<String> all = new ArrayList<>();
        for (Part p : mine.parts()) {
            all.add(p.item() + ": " + SkyTime.number(p.own()) + t(" seus, comprar ", " yours, buy ") + SkyTime.number(p.left()) + (p.known() ? "" : t(", sem preço", ", no price")));
        }
        if (o.coin() > 0) all.add(o.coin() + " " + o.label() + (Double.isNaN(one.paidEach(o.coin())) ? "" : t(", gastando ", ", spending ") + coins(one.paidEach(o.coin())) + t(" em cada", " on each")));
        double each = one.each(o.coin());
        if (!Double.isNaN(each) && !Double.isNaN(usual)) all.add(t("A sua mediana é ", "Your median is ") + coins(usual) + (each <= usual ? t(": esta sai ", ": this one is ") + coins(usual - each) + t(" mais barata", " cheaper") : t(": esta sai ", ": this one is ") + coins(each - usual) + t(" mais cara", " more expensive")));
        rewards(o.farming(), o.garden(), o.bits(), o.gifts(), all);
        if (o.odd()) all.add(t("Parte da oferta não pôde ser lida", "Part of the offer could not be read"));
        return all;
    }

    private static void rewards(long farming, long garden, long bits, List<String> gifts, List<String> to) {
        List<String> all = new ArrayList<>();
        if (farming > 0) all.add(SkyTime.number(farming) + " Farming XP");
        if (garden > 0) all.add(SkyTime.number(garden) + " Garden XP");
        if (bits > 0) all.add(SkyTime.number(bits) + " Bits");
        all.addAll(gifts);
        if (!all.isEmpty()) to.add(String.join(", ", all));
    }

    private void history(float x, float y, float width, float bottom) {
        float box = Math.min(280 * s, width * 0.36F);
        field("who", who, t("Nome do visitante", "Visitor's name"), x, y, box, 30, text -> {
            who = text.strip();
            redo();
        });
        float at = x + box + 34 * s;
        for (int d : DAYS) at = word("days:" + d, d == 0 ? t("Tudo", "All") : d + t(" dias", " days"), at, y + 23 * s, days == d, () -> {
            days = d;
            redo();
        }) + 20 * s;
        y += 62 * s;
        Set<String> kinds = new LinkedHashSet<>();
        for (Visit v : book().visits) if (!v.rarity.isEmpty()) kinds.add(v.rarity);
        if (kinds.size() > 1) {
            at = word("rarity:all", t("Todas as raridades", "Every rarity"), x, y, rarity.isEmpty(), () -> rarity("")) + 20 * s;
            for (String k : kinds) at = word("rarity:" + k, k.charAt(0) + k.substring(1).toLowerCase(Locale.ROOT), at, y, rarity.equals(k), () -> rarity(k)) + 20 * s;
            y += 26 * s;
        }
        if (found.isEmpty()) {
            furthest = 0;
            story(book().visits.isEmpty() ? t("Nenhuma entrega ainda. Uma visita só entra aqui quando o jogo confirma que a oferta foi aceita.", "No deliveries yet. A visit only gets here when the game confirms the offer was accepted.")
                    : t("Nenhuma visita com esse filtro.", "No visits match this filter."), x, y + 14 * s, width);
            return;
        }
        List<String[]> top = new ArrayList<>();
        top.add(of(t("Entregas", "Deliveries"), "" + sum.visits()));
        top.add(of(t("Custo", "Cost"), coins(sum.cost())));
        top.add(of(t("Recebido", "Received"), SkyTime.number(sum.coin()) + " " + found.getFirst().label));
        if (!Double.isNaN(sum.each())) top.add(of(t("Por moeda, no total", "Per coin, overall"), coins(sum.each())));
        if (!Double.isNaN(sum.median())) top.add(of(t("Mediana por visita", "Median per visit"), coins(sum.median())));
        if (sum.farming() > 0) top.add(of("Farming XP", SkyTime.number(sum.farming())));
        if (sum.garden() > 0) top.add(of("Garden XP", SkyTime.number(sum.garden())));
        y = facts(top, x, y + 14 * s, width);
        if (!sum.gifts().isEmpty()) {
            dim(t("Especiais: ", "Special: ") + String.join(", ", sum.gifts().entrySet().stream().map(e -> (e.getValue() > 1 ? e.getValue() + "x " : "") + e.getKey()).toList()), x, y + 10 * s, width);
            y += 24 * s;
        }
        float from = y + 6 * s;
        window(from, bottom);
        y = from - scroll;
        for (int i = 0; i < found.size(); i++, y += ROW * s) {
            if (y + ROW * s < from || y > bottom) continue;
            Visit v = found.get(i);
            ink.fade(arrive(i));
            boolean over = spot("visit:" + i, x, y, width, ROW * s, () -> { });
            ink.text(Style.ROW.at(s), Style.ROW.at(s).fit(v.name, width - 300 * s), x, y + 26 * s, Colors.argb(over ? 1 : 0.92, Colors.WHITE));
            String state = v.state == State.ACCEPTED ? "" : v.state == State.REFUSED ? t("recusada, ", "refused, ") : t("não se sabe se foi aceita, ", "unknown outcome, ");
            dim(state + Instant.ofEpochMilli(v.when).atZone(ZoneId.systemDefault()).format(DAY) + (v.needs.isEmpty() ? "" : ", " + needs(v.needs)), x, y + 45 * s, width - 300 * s);
            boolean done = v.state == State.ACCEPTED;
            right(Style.VALUE.at(s), v.coin > 0 ? SkyTime.number(v.coin) + " " + v.label : "", x + width - 130 * s, y + 36 * s, done ? Colors.WHITE : Colors.DIM);
            right(Style.VALUE.at(s), v.partial ? "?" : coins(v.cost()), x + width, y + 36 * s, done ? Colors.WHITE : Colors.DIM);
            if (over) {
                List<String> more = new ArrayList<>();
                v.needs.forEach((item, n) -> more.add(String.format("%,d ", n) + item));
                rewards(v.farming, v.garden, v.bits, v.gifts, more);
                if (!more.isEmpty()) tip(more);
            }
            rule(x, y + ROW * s - line(), width);
            ink.fade(1);
        }
        end(x, from, width, bottom, found.size() * ROW * s);
    }

    private void rarity(String next) {
        rarity = next;
        redo();
    }

    // ---- composter

    private void composter(float x, float y, float width, float bottom) {
        GardenBook b = book();
        if (b.machine == null) {
            furthest = 0;
            story(t("Abra o Composter uma vez, ou deixe a lista do Composter ligada no Tab. O mod lê quanto há dentro e diz o que pôr para ele durar até você voltar.",
                    "Open the Composter once, or keep the Composter widget on in the tab list. The mod reads what is inside and tells you what to add so it lasts until you are back."), x, y + 14 * s, width);
            return;
        }
        String back = t("Até eu voltar", "Until I'm back");
        String full = t("Encher", "Fill up");
        String mine = t("Aproveitar meu estoque", "Use my own stock");
        String first = t("Visitantes primeiro", "Visitors first");
        float at = x;
        float line = y;
        for (Object[] o : new Object[][] {{"back", back, !b.fill}, {"full", full, b.fill}, {"mine", mine, b.mine}, {"first", first, b.visitorsFirst}}) {
            String name = (String) o[1];
            if (at + pillWidth(name) > x + width) {
                at = x;
                line += 40 * s;
            }
            pill((String) o[0], name, at, line, pillWidth(name), 32 * s, (boolean) o[2], () -> Garden.BOOK.change(book -> {
                switch ((String) o[0]) {
                    case "back" -> book.fill = false;
                    case "full" -> book.fill = true;
                    case "mine" -> book.mine = !book.mine;
                    default -> book.visitorsFirst = !book.visitorsFirst;
                }
            }));
            at += pillWidth(name) + (o[0].equals("full") ? 26 : 10) * s;
        }
        y = line + 46 * s;
        field("away", b.away, t("8h, 1h30 ou 22:30", "8h, 1h30 or 22:30"), x, y, 170 * s, 8, text -> {
            if (CompostPlan.span(text, java.time.LocalTime.now()) > 0) Garden.BOOK.change(book -> book.away = text.strip());
        });
        dim(t("Quanto tempo você fica fora, ou a hora em que volta", "How long you are away, or the time you are back"), x + 190 * s, y + 24 * s, width - 190 * s);
        y += 62 * s;
        CompostPlan plan = Composters.plan();
        if (plan == null) {
            furthest = 0;
            dim(t("Fazendo as contas", "Working it out"), x, y + 14 * s, width);
            return;
        }
        float from = y - 12 * s;
        window(from, bottom);
        y -= scroll;
        List<String[]> top = new ArrayList<>();
        long lasts = plan.now().lasts();
        top.add(of(t("Agora dura até", "Now it lasts until"), lasts <= 0 ? t("parado", "stopped") : Composters.until(lasts), lasts <= 0 ? Colors.DANGER : Colors.WHITE));
        top.add(of(t("Abastecido, até", "Once filled, until"), Composters.until(plan.after().lasts()) + " (" + SkyTime.span(plan.after().lasts()) + ")", plan.falls() && !b.fill ? Colors.DANGER : Colors.READY));
        top.add(of(t("Acaba primeiro", "Runs out first"), Composters.kind(plan.after().limit())));
        top.add(of(t("Sai com certeza", "Guaranteed output"), plan.yield().sure() + " Compost"));
        if (plan.now().multi() > 0) top.add(of(t("Em média", "On average"), String.format(Locale.ROOT, "%.1f", plan.yield().mean())));
        if (!Double.isNaN(plan.yield().margin())) top.add(of(t("Margem no período", "Margin over that time"), coins(plan.yield().margin()), plan.yield().margin() >= 0 ? Colors.READY : Colors.DANGER));
        top.add(of(t("Falta comprar", "Left to buy"), plan.paid() > 0 ? coins(plan.paid()) : t("nada", "nothing")));
        y = facts(top, x, y + 8 * s, width);
        if (plan.falls() && !b.fill) {
            dim(plan.now().longest() < plan.asked() ? t("Não cabe o bastante para esse tempo: volte antes ou suba a capacidade.", "It can't hold enough for that long: come back sooner or raise its capacity.")
                    : t("Falta preço ou item para cobrir o tempo todo.", "Not enough prices or items to cover the whole time."), x, y + 6 * s, width);
            y += 22 * s;
        }
        if (!b.levels) {
            dim(t("Abra Composter Upgrades uma vez: sem os níveis, a conta usa os do começo.", "Open Composter Upgrades once: without the levels, this assumes the starting ones."), x, y + 6 * s, width);
            y += 22 * s;
        }
        y += 14 * s;
        ink.text(Style.ROW.at(s), t("O que pôr", "What to add"), x, y + 14 * s, Colors.argb(1, Colors.WHITE));
        if (plan.picks().values().stream().anyMatch(p -> p.own() > 0)) {
            boolean kept = plan.picks().entrySet().stream().allMatch(e -> e.getValue().own() == b.kept.getOrDefault(e.getKey(), 0L));
            String text = kept ? t("Separado", "Set aside") : t("Separar os meus", "Set mine aside");
            pill("keep", text, x + width - pillWidth(text), y - 6 * s, pillWidth(text), 30 * s, kept, () -> {
                if (kept) Garden.BOOK.change(book -> book.kept.clear());
                else Composters.keep(plan);
            });
        }
        y += 30 * s;
        if (plan.picks().isEmpty()) {
            dim(t("Nada: o que está dentro já basta.", "Nothing: what is inside is already enough."), x, y + 14 * s, width);
            y += 34 * s;
        }
        for (var e : plan.picks().entrySet()) {
            y = pick(e.getKey(), e.getValue(), x, y, width);
        }
        if (!plan.matter().proven() || !plan.fuel().proven()) {
            dim(t("A melhor mistura encontrada; pode haver outra um pouco mais barata.", "The best mix found; a slightly cheaper one may exist."), x, y + 18 * s, width);
            y += 28 * s;
        }
        if (!plan.raises().isEmpty()) y = raises(plan, x, y + 30 * s, width);
        end(x, from, width, bottom, y + scroll - from + 20 * s);
    }

    private float pick(String id, Pick p, float x, float y, float width) {
        float tall = 48 * s;
        long shop = p.n() - p.own();
        String name = ItemDrawer.name(id);
        boolean over = spot("pick:" + id, x, y, width, tall, () -> KeyCommands.send(shop > 0 ? "bz " + name : "gfs " + id + " " + p.own()));
        ItemStack icon = icon(id);
        if (!icon.isEmpty()) item(icon, x, y + 10 * s, 28 * s, false);
        ink.text(Style.ROW.at(s), Style.ROW.at(s).fit(String.format("%,d ", p.n()) + name, width - 260 * s), x + 42 * s, y + 30 * s, Colors.argb(over ? 1 : 0.92, Colors.WHITE));
        String own = p.own() > 0 ? SkyTime.number(p.own()) + t(" seus", " yours") : "";
        right(Style.VALUE.at(s), shop <= 0 ? own : (own.isEmpty() ? "" : own + ", ") + t("comprar por ", "buy for ") + coins(p.paid()), x + width, y + 30 * s, shop <= 0 ? Colors.READY : Colors.WHITE);
        if (over) tip(List.of(shop > 0 ? t("Clique para abrir no Bazar", "Click to open in the Bazaar") : t("Clique para tirar dos sacks", "Click to take from your sacks")));
        rule(x, y + tall - line(), width);
        return y + tall;
    }

    private float raises(CompostPlan plan, float x, float y, float width) {
        ink.text(Style.ROW.at(s), t("Próximo nível de cada melhoria", "Next level of each upgrade"), x, y + 14 * s, Colors.argb(1, Colors.WHITE));
        dim(t("Abastecendo cheio e voltando depois de ", "Filling it up and coming back after ") + SkyTime.span(plan.asked()), x, y + 36 * s, width);
        y += 50 * s;
        for (Raise r : plan.raises()) {
            boolean over = spot("raise:" + r.up().name().toLowerCase(Locale.ROOT), x, y, width, 54 * s, () -> { });
            ink.text(Style.ROW.at(s), Style.ROW.at(s).fit(r.up().title + " " + r.step().level, width - 240 * s), x, y + 24 * s, Colors.argb(1, Colors.WHITE));
            dim((Double.isNaN(r.coins()) ? t("sem preço", "no price") : coins(r.coins())) + (r.step().coin > 0 ? t(" e ", " and ") + SkyTime.number(r.step().coin) + " " + r.step().label : ""), x, y + 43 * s, width - 240 * s);
            boolean pays = !Double.isNaN(r.back());
            String back = Double.isNaN(r.perHour()) ? t("sem preço", "no price") : !pays && r.perHour() > 0 ? t("rende mais", "earns more") : pays ? t("volta em ", "pays back in ") + hours(r.back()) : t("não rende mais", "earns nothing more");
            right(Style.VALUE.at(s), back, x + width, y + 24 * s, pays ? Colors.READY : Colors.DIM);
            if (r.perHour() > 0) right(Style.DETAIL.at(s), "+" + coins(r.perHour()) + t(" por hora", " per hour") + (r.step().coin > 0 ? t(", fora o ", ", not counting ") + r.step().label : ""), x + width, y + 43 * s, Colors.DIM);
            if (over) tip(r.step().items.entrySet().stream().map(e -> String.format("%,d ", e.getValue()) + e.getKey()).toList());
            rule(x, y + 54 * s - line(), width);
            y += 54 * s;
        }
        return y;
    }

    private static String hours(double hours) { return hours < 48 ? SkyTime.span((long) (hours * 3_600_000)) : String.format(Locale.ROOT, "%.0f", hours / 24) + t(" dias", " days"); }

    // ---- concurso

    private void contest(float x, float y, float width, float bottom) {
        GardenBook b = book();
        float at = x;
        for (String o : Contests.BRACKETS) at = word("bracket:" + o.toLowerCase(Locale.ROOT), Garden.bracket(o), at, y + 18 * s, b.goal.equals(o), () -> Garden.BOOK.change(book -> book.goal = o)) + 22 * s;
        y += 52 * s;
        float from = y - 12 * s;
        window(from, bottom);
        y -= scroll;
        Garden.Now n = Garden.now();
        if (n != null) y = live(n, x, y, width);
        List<String> next = n != null ? List.of() : Contests.crops(SkyBlock.tab().section("Jacob's Contest"));
        if (!next.isEmpty()) {
            ink.text(Style.ROW.at(s), t("No próximo", "Coming up"), x, y + 14 * s, Colors.argb(1, Colors.WHITE));
            y += 30 * s;
            for (String c : next) y = crop("next:", c, x, y, width);
            y += 24 * s;
        }
        Set<String> crops = new java.util.TreeSet<>(b.pace.keySet());
        for (Contests.Result r : b.contests) crops.add(r.crop);
        crops.removeAll(next);
        if (crops.isEmpty() && next.isEmpty() && n == null) {
            story(t("Abra Your Contests no Jacob: o mod guarda os cortes de cada faixa. Com cinco concursos da mesma cultura ele já diz onde o seu ritmo termina.",
                    "Open Your Contests at Jacob: the mod keeps each bracket's cutoffs. With five contests of the same crop it can tell where your pace ends up."), x, y + 14 * s, width);
            y += 80 * s;
        } else if (!crops.isEmpty()) {
            ink.text(Style.ROW.at(s), t("Suas culturas", "Your crops"), x, y + 14 * s, Colors.argb(1, Colors.WHITE));
            y += 30 * s;
            for (String c : crops) y = crop("crop:", c, x, y, width);
        }
        end(x, from, width, bottom, y + scroll - from + 20 * s);
    }

    private float live(Garden.Now n, float x, float y, float width) {
        String name = Garden.bracket(n.bracket());
        boolean measured = !Double.isNaN(n.pace());
        ItemStack icon = icon(Visitors.code(n.live().crop()));
        float text = x;
        if (!icon.isEmpty()) {
            item(icon, x, y - 8 * s, 34 * s, false);
            text += 48 * s;
        }
        String line = n.live().score() < 0 ? n.live().crop() + t(": ainda sem pontos", ": no points yet") : !measured ? n.live().crop() + t(": medindo o seu ritmo", ": measuring your pace")
                : n.goal() == 0 ? t("Termina em ", "Ends at ") + coins(n.forecast().projected()) : name + t(": termina em ", ": ends at ") + coins(n.forecast().projected())
                + (n.forecast().missing() > 0 ? t(", faltam ", ", short by ") + coins(n.forecast().missing()) : t(", você alcança", ", you make it"));
        ink.text(Style.HERO.at(s), Style.HERO.at(s).fit(line, width - (text - x)), text, y + 18 * s, Colors.argb(1, measured && n.goal() > 0 ? n.forecast().missing() > 0 ? Colors.DANGER : Colors.READY : Colors.WHITE));
        y += 52 * s;
        List<String[]> all = new ArrayList<>();
        all.add(of(t("Pontos", "Points"), n.live().score() < 0 ? "?" : Words.whole(n.live().score())));
        all.add(of(t("Tempo", "Time left"), SkyTime.span(n.live().left())));
        if (measured) all.add(of(t("Por minuto", "Per minute"), coins(n.pace())));
        if (n.goal() > 0) {
            all.add(of(n.mine() > 0 ? t("Sua meta", "Your goal") : t("Corte de ", "Cutoff for ") + name, coins(n.goal())));
            if (measured) all.add(of(t("Precisa por minuto", "Needed per minute"), coins(n.forecast().needed())));
        }
        if (!n.live().bracket().isEmpty()) all.add(of(t("Agora você está em", "Right now you are in"), Garden.bracket(n.live().bracket())));
        if (!Double.isNaN(n.live().top())) all.add(of(t("Entre os melhores", "Among the top"), String.format(Locale.ROOT, "%.1f%%", n.live().top())));
        if (!Double.isNaN(n.fortune()) && n.fortune() > n.have()) all.add(of("Farming Fortune", (long) Math.ceil(n.fortune()) + " (+" + (long) Math.ceil(n.fortune() - n.have()) + ")"));
        y = facts(all, x, y, width);
        if (!Double.isNaN(n.fortune()) && n.fortune() > n.have()) {
            dim(t("A Fortune vale mantendo o mesmo ritmo de quebra.", "The Fortune assumes you keep breaking at the same pace."), x, y + 4 * s, width);
            y += 22 * s;
        }
        if (n.goal() == 0) {
            dim(t("Histórico insuficiente: ", "Not enough history: ") + n.cut().samples() + t(" de 5 cortes. Escreva uma meta ou abra Your Contests.", " of 5 cutoffs. Type a goal or open Your Contests."), x, y + 4 * s, width);
            y += 22 * s;
        }
        goal(n.live().crop(), x, y + 6 * s);
        return y + 74 * s;
    }

    private void goal(String c, float x, float y) {
        long mine = book().goals.getOrDefault(c, 0L);
        field("goal", mine > 0 ? "" + mine : "", t("Sua meta de pontos", "Your own goal"), x, y, 200 * s, 12, text -> {
            long to = (long) Digits.amount(text);
            Garden.BOOK.change(book -> {
                if (to > 0) book.goals.put(c, to);
                else book.goals.remove(c);
            });
        });
    }

    private float crop(String key, String c, float x, float y, float width) {
        GardenBook b = book();
        Cut cut = Contests.cut(b.contests, c, b.goal, Garden.wide());
        double pace = b.pace.getOrDefault(c, 0.0);
        long mine = b.goals.getOrDefault(c, 0L);
        long goal = mine > 0 ? mine : cut.enough() ? cut.value() : 0;
        boolean open = crop.equals(c);
        spot(key + c, x, y, width, ROW * s, () -> {
            crop = open ? "" : c;
            stop();
        });
        ItemStack icon = icon(Visitors.code(c));
        if (!icon.isEmpty()) item(icon, x, y + 14 * s, 30 * s, false);
        float text = x + 44 * s;
        float left = width - 300 * s;
        ink.text(Style.ROW.at(s), Style.ROW.at(s).fit(c, left), text, y + 26 * s, Colors.argb(1, Colors.WHITE));
        dim(pace > 0 ? t("Seu melhor ritmo: ", "Your best pace: ") + coins(pace) + t(" por minuto, ", " per minute, ") + coins(pace * 20) + t(" no concurso", " in a contest") : t("Ainda sem o seu ritmo", "Your pace is not known yet"), text, y + 45 * s, left);
        String value = mine > 0 ? t("meta ", "goal ") + coins(mine) : cut.enough() ? Garden.bracket(b.goal) + " " + coins(cut.value()) : t("histórico insuficiente", "not enough history");
        right(Style.VALUE.at(s), value, x + width, y + 26 * s, goal > 0 ? Colors.WHITE : Colors.DIM);
        if (goal > 0 && pace > 0) {
            double over = pace * 20 - goal;
            right(Style.DETAIL.at(s), over >= 0 ? t("sobram ", "ahead by ") + coins(over) : t("faltam ", "short by ") + coins(-over), x + width, y + 45 * s, over >= 0 ? Colors.READY : Colors.DANGER);
        } else right(Style.DETAIL.at(s), cut.samples() + t(" concursos", " contests"), x + width, y + 45 * s, Colors.DIM);
        rule(x, y + ROW * s - line(), width);
        y += ROW * s;
        if (!open) return y;
        List<String[]> all = new ArrayList<>();
        for (String o : Contests.BRACKETS) {
            Cut k = Contests.cut(b.contests, c, o, Garden.wide());
            if (k.samples() > 0) all.add(of(Garden.bracket(o), k.enough() ? coins(k.value()) + " (" + coins(k.low()) + t(" a ", " to ") + coins(k.high()) + ")" : k.samples() + t(" de 5", " of 5"), k.enough() ? Colors.WHITE : Colors.DIM));
        }
        if (!all.isEmpty()) y = facts(all, text, y + 24 * s, width - 44 * s);
        dim(t("O corte do meio dos últimos ", "The middle cutoff of the last ") + cut.samples() + t(" concursos que você abriu; entre parênteses, onde ficou a metade deles.", " contests you opened; in brackets, where half of them landed."), text, y + 14 * s, width - 44 * s);
        if (Garden.now() == null) goal(c, text, y + 28 * s);
        return y + 84 * s;
    }
}
