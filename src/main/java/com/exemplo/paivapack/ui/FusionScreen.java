package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.core.Fusion;
import com.exemplo.paivapack.core.Fusion.Answer;
import com.exemplo.paivapack.core.Fusion.Route;
import com.exemplo.paivapack.core.Fusion.Shard;
import com.exemplo.paivapack.core.Fusion.Step;
import com.exemplo.paivapack.core.Orders;
import com.exemplo.paivapack.core.ShardStock.Book;
import com.exemplo.paivapack.core.ShardStock.Hunt;
import com.exemplo.paivapack.core.ShardStock.Pin;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.inventory.ItemDrawer;
import com.exemplo.paivapack.inventory.Trade;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.ShardKeeper;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/** O plano de fusão: comprar pronto, fundir ou misturar, e o passo a passo. */
public final class FusionScreen extends InkScreen {
    private enum Page { PLAN, STOCK }

    private static final float ROW = 54;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private Page page = Page.PLAN;
    private boolean picking;
    private boolean tree;
    private String query = "";
    private List<Integer> found = List.of();
    private final Set<String> closed = new HashSet<>();
    private final Map<String, ItemStack> icons = new HashMap<>();

    public FusionScreen() { super("PaivaSky", null); }

    private static Book book() { return ShardKeeper.BOOK.get(); }

    private static List<Shard> all() { return ShardKeeper.table().shards(); }

    private static String name(int i) { return all().get(i).name(); }

    private void go(Page next) {
        page = next;
        picking = false;
        input = null;
        typing = null;
        enter();
    }

    private void change(Consumer<Book> job) {
        ShardKeeper.BOOK.change(job);
        ShardKeeper.think();
    }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        mark(t("Fusão de shards", "Shard fusion"), margin, top);
        float at = w - margin;
        for (Page p : List.of(Page.STOCK, Page.PLAN)) {
            String name = p == Page.PLAN ? t("Plano", "Plan") : t("Seus shards", "Your shards");
            at -= pillWidth(name);
            pill("page:" + p.name().toLowerCase(Locale.ROOT), name, at, top - 20 * s, pillWidth(name), 28 * s, page == p, () -> go(p));
            at -= 10 * s;
        }
        float base = top + (tall ? 52 : 38) * s;
        float bottom = h - (tall ? 56 : 22) * s;
        Style big = tall ? Style.FIGURE : Style.FIGURE_SMALL;
        if (!ShardKeeper.BOOK.ready()) {
            title(big, t("Lendo os seus shards", "Reading your shards"), margin, base, Colors.WHITE);
            return;
        }
        ShardKeeper.think();
        float y = base + (tall ? 30 : 12) * s;
        float width = w - 2 * margin;
        Pin p = book().pin;
        if (page == Page.STOCK) stock(big, margin, base, y, width, bottom);
        else if (p == null || picking) pick(big, margin, base, y, width, bottom);
        else plan(p, big, margin, base, y, width, bottom);
    }

    // ---- peças

    private void right(Type type, String text, float end, float base, int color) { ink.text(type, text, end - type.width(text), base, Colors.argb(1, color)); }

    private void dim(String text, float x, float base, float width) { ink.text(Style.DETAIL.at(s), Style.DETAIL.at(s).fit(text, width), x, base, Colors.argb(1, Colors.DIM)); }

    private float say(String text, float x, float y, float width) {
        Type body = Style.DETAIL.at(s);
        for (String l : body.wrap(text, Math.min(width, 760 * s))) {
            ink.text(body, l, x, y, Colors.argb(1, Colors.DIM));
            y += 21 * s;
        }
        return y;
    }

    private float head(String text, float x, float y) {
        ink.text(Style.ROW.at(s), text, x, y + 42 * s, 0xFFFFFFFF);
        return y + 50 * s;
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
        return y + 40 * s;
    }

    private ItemStack icon(int i) {
        return icons.computeIfAbsent(all().get(i).id(), id -> ItemDrawer.catalog() == null || ItemDrawer.catalog().get(id) == null ? ItemStack.EMPTY : ItemDrawer.of(id));
    }

    /** Sem os desenhos dos shards, o texto começa na margem. */
    private float indent() { return ItemDrawer.catalog() != null && ItemDrawer.catalog().get(all().getFirst().id()) != null ? 42 * s : 0; }

    private void picture(int i, float x, float y) {
        ItemStack icon = icon(i);
        if (!icon.isEmpty()) item(icon, x, y, 28 * s, false);
    }

    private float row(int i, String title, String sub, String value, int color, float x, float y, float width) {
        picture(i, x, y + 12 * s);
        ink.text(Style.ROW.at(s), Style.ROW.at(s).fit(title, width - 220 * s), x + indent(), y + (sub.isEmpty() ? 33 : 24) * s, 0xFFFFFFFF);
        if (!sub.isEmpty()) dim(sub, x + indent(), y + 42 * s, width - 220 * s);
        right(Style.VALUE.at(s), value, x + width, y + 33 * s, color);
        ink.rect(x, y + ROW * s - line(), width, line(), Colors.argb(0.1, Colors.WHITE));
        return y + ROW * s;
    }

    private void end(float x, float from, float width, float bottom, float content) {
        noWindow();
        furthest = Math.max(0, content - (bottom - from));
        rail(x + width + 16 * s, from, bottom, content);
    }

    private static String coins(double v) { return SkyTime.number(v); }

    // ---- escolher o shard

    private void pick(Style big, float x, float base, float y, float width, float bottom) {
        title(big, t("O que você quer?", "What do you want?"), x, base, Colors.WHITE);
        field("search", query, t("Que shard você quer?", "Which shard do you want?"), x, y, 320 * s, 40, text -> { });
        if (picking) word("back", t("Voltar", "Back"), x + 348 * s, y + 23 * s, false, () -> picking = false);
        y += 56 * s;
        if (found.isEmpty() && query.isEmpty()) {
            say(t("Digite o nome do shard. O mod compara comprar pronto, fundir e misturar os dois, com o que você já tem na Hunting Box, e mostra a ordem das fusões.",
                    "Type a shard name. The mod compares buying it, fusing it and mixing both, using what is already in your Hunting Box, and shows the order of the fusions."), x, y + 14 * s, width);
            return;
        }
        float from = y;
        window(from, bottom);
        y -= scroll;
        for (int i : found) {
            Shard one = all().get(i);
            spot("shard:" + one.id(), x, y, width, ROW * s, () -> {
                Pin p = new Pin();
                p.id = one.id();
                p.count = book().own(one.id()) + 1;
                change(b -> b.pin = p);
                go(Page.PLAN);
            });
            double price = ShardKeeper.rates().buy(one.id(), 1);
            y = row(i, one.name(), t("Você tem ", "You have ") + book().own(one.id()), price > 0 ? coins(price) : t("sem preço", "no price"), price > 0 ? Colors.WHITE : Colors.DIM, x, y, width);
        }
        if (found.isEmpty()) y = say(t("Nenhum shard com esse nome.", "No shard with that name."), x, y + 14 * s, width);
        end(x, from, width, bottom, y + scroll - from);
    }

    @Override
    protected void typed(String text) {
        if (!"search".equals(typing)) return;
        query = text.strip();
        scroll = scrollTo = 0;
        String q = query.toLowerCase(Locale.ROOT);
        List<Integer> hits = new ArrayList<>();
        if (!q.isEmpty()) for (int i = 0; i < all().size(); i++) if (name(i).toLowerCase(Locale.ROOT).contains(q)) hits.add(i);
        hits.sort(Comparator.comparing((Integer i) -> !name(i).toLowerCase(Locale.ROOT).startsWith(q)).thenComparing(FusionScreen::name));
        found = hits;
    }

    // ---- o plano

    private void plan(Pin p, Style big, float x, float base, float y, float width, float bottom) {
        Integer target = ShardKeeper.table().byId().get(p.id);
        if (target == null) {
            picking = true;
            return;
        }
        long want = ShardKeeper.want(p);
        Answer a = ShardKeeper.answer();
        boolean fresh = ShardKeeper.fresh();
        boolean alone = Trade.alone();
        Route r = a == null ? null : a.best();
        String head = !fresh || a == null ? t("Calculando ", "Working out ") + name(target)
                : a.need() == 0 ? t("Você já tem ", "You already have ") + want + " " + name(target)
                : r == null ? t("Sem caminho para ", "No way to ") + name(target)
                : alone ? (r.hunted() == 0 ? want + " " + name(target) + t(" com o que você tem", " from what you have") : t("Cace ", "Hunt ") + r.hunted() + t(" para ter ", " to get ") + want + " " + name(target))
                : coins(r.paid() + (book().worth ? r.worth() : 0)) + t(" para ter ", " for ") + want + " " + name(target);
        title(big, big.at(s).fit(head, width), x, base, fresh && a != null ? a.need() == 0 ? Colors.READY : r == null ? Colors.DANGER : Colors.WHITE : Colors.WHITE);
        // A meta
        float at = word("goal:have", t("Ter", "Have"), x, y + 23 * s, p.level == 0, () -> change(b -> b.pin.level = 0)) + 24 * s;
        field("count", p.level == 0 ? "" + p.count : "", "", at, y, 64 * s, 6, text -> number(text, n -> change(b -> {
            b.pin.count = Math.clamp(n, 1, 100_000);
            b.pin.level = 0;
        })));
        at += 88 * s;
        at = word("goal:level", t("Nível", "Level"), at, y + 23 * s, p.level > 0, () -> change(b -> b.pin.level = Math.min(10, b.level.getOrDefault(p.id, 0) + 1))) + 24 * s;
        field("level", p.level > 0 ? "" + p.level : "", "", at, y, 44 * s, 2, text -> number(text, n -> change(b -> b.pin.level = Math.clamp(n, 1, 10))));
        at += 72 * s;
        String other = t("Trocar shard", "Change shard");
        pill("change", other, x + width - pillWidth(other), y + 4 * s, pillWidth(other), 28 * s, false, () -> {
            picking = true;
            query = "";
            found = List.of();
            enter();
        });
        y += 44 * s;
        if (!alone) {
            at = word("worth:off", t("Gastar menos agora", "Spend less now"), x, y + 18 * s, !book().worth, () -> change(b -> b.worth = false)) + 24 * s;
            word("worth:on", t("Menor custo total", "Lowest total cost"), at, y + 18 * s, book().worth, () -> change(b -> b.worth = true));
            y += 34 * s;
        }
        float from = y;
        window(from, bottom);
        y += 20 * s - scroll;
        if (p.level > 0 && !book().level.containsKey(p.id)) y = say(t("Nível atual não visto: a conta começa do zero. Abra o Attribute Menu para corrigir.", "Current level not seen: counting from zero. Open the Attribute Menu to fix it."), x, y, width) + 8 * s;
        if (a != null && a.need() > 0) {
            if (r == null) y = say(alone ? t("Nenhuma fusão começa com algo que você tem ou consegue caçar.", "No fusion starts from something you have or can hunt.")
                    : t("Não há preço nem fusão possível para esse shard agora.", "There is no price and no possible fusion for this shard right now."), x, y, width);
            else y = route(a, r, target, alone, x, y, width);
        }
        y += 34 * s;
        y = say(book().when == 0 ? t("Abra a Hunting Box, todas as páginas, para o mod saber o que você tem.", "Open every page of your Hunting Box so the mod knows what you have.")
                : book().unsure ? t("Uma fusão não foi identificada: abra a Hunting Box para acertar o estoque.", "One fusion was not identified: open the Hunting Box to fix your stock.")
                : t("Hunting Box vista em ", "Hunting Box seen on ") + DAY.format(Instant.ofEpochMilli(book().when).atZone(ZoneId.systemDefault())), x, y, width);
        end(x, from, width, bottom, y + scroll - from);
    }

    private static void number(String text, Consumer<Integer> then) {
        try {
            then.accept(Integer.parseInt(text.replaceAll("[.,\\s]", "")));
        } catch (NumberFormatException e) {
            // não era um número: a meta fica como estava
        }
    }

    private float route(Answer a, Route r, int target, boolean alone, float x, float y, float width) {
        double total = r.paid() + (book().worth ? r.worth() : 0);
        List<String[]> top = new ArrayList<>();
        if (!alone) {
            top.add(new String[] {r.proven() ? t("Mais barata", "Cheapest") : t("Melhor rota encontrada", "Best route found"), coins(total), "" + Colors.READY});
            top.add(new String[] {t("Comprar pronto", "Buy it done"), a.ready() == null ? t("sem preço", "no price") : coins(a.ready().paid())});
            top.add(new String[] {t("Só fundindo", "Fusing only"), a.fused() == null ? t("não dá", "not possible") : coins(a.fused().paid() + (book().worth ? a.fused().worth() : 0))});
            if (a.ready() != null && a.ready().paid() - total > 1) top.add(new String[] {t("Economia", "You save"), coins(a.ready().paid() - total), "" + Colors.READY});
            if (r.worth() > 0) top.add(new String[] {t("Shards seus gastos", "Your shards used"), coins(r.worth())});
        }
        top.add(new String[] {t("Fusões", "Fusions"), "" + r.fusions()});
        y = facts(top, x, y, width);
        Hunt h = book().hunts.get(all().get(target).id());
        double hour = h == null ? Double.NaN : h.hour();
        if (all().get(target).hunt()) y = say(t("Caçando direto: ", "Hunting it directly: ") + (Double.isNaN(hour) ? t("o mod ainda não mediu o seu ritmo com esse shard.", "the mod has not measured your pace with this shard yet.")
                : SkyTime.span(Math.round(a.need() / hour * 3_600_000)) + t(", no seu ritmo de ", ", at your pace of ") + SkyTime.number(hour) + t(" por hora.", " per hour.")), x, y + 12 * s, width);
        if (!r.steps().isEmpty()) {
            float at = word("view:steps", t("Passo a passo", "Step by step"), x, y + 26 * s, !tree, () -> tree = false) + 24 * s;
            word("view:tree", t("Árvore", "Tree"), at, y + 26 * s, tree, () -> tree = true);
            y += 38 * s;
            if (tree) y = branch(r, target, a.need(), 0, new HashSet<>(), x, y, width);
            else for (Step st : r.steps()) y = step(st, alone, x, y, width);
        }
        if (!r.buy().isEmpty()) {
            y = head(alone ? t("Para caçar", "To hunt") : t("Para comprar", "To buy"), x, y);
            for (var e : r.buy().entrySet()) {
                int i = e.getKey();
                Hunt one = book().hunts.get(all().get(i).id());
                String time = one == null || Double.isNaN(one.hour()) ? "" : t("caçando, ", "hunting, ") + SkyTime.span(Math.round(e.getValue() / one.hour() * 3_600_000));
                if (!alone) spot("buy:" + all().get(i).id(), x, y, width, ROW * s, () -> KeyCommands.send(Orders.buy(name(i) + " Shard", false)));
                y = row(i, e.getValue() + " " + name(i), time, alone ? "" : coins(ShardKeeper.rates().buy(all().get(i).id(), e.getValue())), Colors.WHITE, x, y, width);
            }
        }
        if (!r.used().isEmpty()) {
            y = head(t("Do seu estoque", "From your stock"), x, y);
            for (var e : r.used().entrySet()) y = mine(e.getKey(), e.getValue() + " " + name(e.getKey()), x, y, width);
        }
        if (!r.left().isEmpty()) {
            StringBuilder left = new StringBuilder();
            r.left().forEach((i, n) -> left.append(left.isEmpty() ? "" : ", ").append(n).append(' ').append(name(i)));
            y = say(t("Sobra depois: ", "Left over: ") + left + ".", x, y + 24 * s, width);
        }
        return y;
    }

    private float step(Step st, boolean alone, float x, float y, float width) {
        String title = in(st) + t(" viram ", " become ") + st.yields() + " " + name(st.out());
        return row(st.out(), title, st.times() == 1 ? t("1 vez", "once") : st.times() + t(" vezes", " times"), alone ? "" : coins(st.cost()), Colors.WHITE, x, y, width);
    }

    private static String in(Step st) {
        int a = all().get(st.a()).need();
        int b = all().get(st.b()).need();
        return st.a() == st.b() ? a + b + " " + name(st.a()) : a + " " + name(st.a()) + " + " + b + " " + name(st.b());
    }

    /** De cima para baixo: cada shard e do que ele é feito. O que já apareceu aberto não abre de novo. */
    private float branch(Route r, int shard, long count, int depth, Set<Integer> open, float x, float y, float width) {
        List<Step> made = r.steps().stream().filter(st -> st.out() == shard).toList();
        float in = x + depth * 26 * s;
        boolean again = !made.isEmpty() && !open.add(shard);
        String id = all().get(shard).id();
        boolean shut = closed.contains(id);
        if (!made.isEmpty() && !again) spot("node:" + id, x, y, width, 34 * s, () -> { if (!closed.remove(id)) closed.add(id); });
        picture(shard, in, y + 3 * s);
        ink.text(Style.BODY.at(s), (made.isEmpty() || again ? "" : shut ? "+ " : "- ") + count + " " + name(shard), in + (indent() > 0 ? 38 * s : 0), y + 22 * s, 0xFFFFFFFF);
        long buy = r.buy().getOrDefault(shard, 0L);
        String how = again ? t("contado acima", "counted above") : !made.isEmpty() ? t("fundir", "fuse") + (buy > 0 ? t(", comprar ", ", buy ") + buy : "") : buy > 0 ? r.used().containsKey(shard) ? t("estoque e compra", "stock and buying") : Trade.alone() ? t("caçar", "hunt") : t("comprar", "buy") : t("do estoque", "from stock");
        right(Style.DETAIL.at(s), how, x + width, y + 22 * s, Colors.DIM);
        ink.rect(in, y + 34 * s - line(), width - (in - x), line(), Colors.argb(0.1, Colors.WHITE));
        y += 34 * s;
        if (again || shut || depth > 12) return y;
        for (Step st : made) {
            long na = st.times() * all().get(st.a()).need();
            long nb = st.times() * all().get(st.b()).need();
            if (st.a() == st.b()) y = branch(r, st.a(), na + nb, depth + 1, open, x, y, width);
            else {
                y = branch(r, st.a(), na, depth + 1, open, x, y, width);
                y = branch(r, st.b(), nb, depth + 1, open, x, y, width);
            }
        }
        return y;
    }

    /** Uma linha de shard do jogador, com quantos ele não quer gastar. */
    private float mine(int i, String title, float x, float y, float width) {
        String id = all().get(i).id();
        long kept = book().kept.getOrDefault(id, 0L);
        picture(i, x, y + 12 * s);
        ink.text(Style.ROW.at(s), Style.ROW.at(s).fit(title, width - 260 * s), x + indent(), y + 24 * s, 0xFFFFFFFF);
        dim(t("Você tem ", "You have ") + book().own(id) + (kept > 0 ? t(", ", ", ") + kept + t(" guardados", " set aside") : ""), x + indent(), y + 42 * s, width - 260 * s);
        String label = t("Não gastar", "Keep");
        right(Style.DETAIL.at(s), label, x + width - 84 * s, y + 31 * s, Colors.DIM);
        field("keep:" + id, kept == 0 ? "" : "" + kept, "0", x + width - 70 * s, y + 8 * s, 70 * s, 6, text -> {
            if (text.isBlank()) change(b -> b.kept.remove(id));
            else number(text, n -> change(b -> {
                if (n <= 0) b.kept.remove(id);
                else b.kept.put(id, (long) n);
            }));
        });
        ink.rect(x, y + ROW * s - line(), width, line(), Colors.argb(0.1, Colors.WHITE));
        return y + ROW * s;
    }

    // ---- o que o jogador tem

    private void stock(Style big, float x, float base, float y, float width, float bottom) {
        title(big, t("Seus shards", "Your shards"), x, base, Colors.WHITE);
        List<Integer> have = new ArrayList<>();
        for (int i = 0; i < all().size(); i++) if (book().own(all().get(i).id()) > 0) have.add(i);
        if (have.isEmpty()) {
            say(t("Abra a Hunting Box, todas as páginas. O que está nela aparece aqui, e você escolhe o que não quer gastar.", "Open every page of your Hunting Box. What is in it shows up here, and you choose what to keep."), x, y + 20 * s, width);
            return;
        }
        have.sort(Comparator.comparingLong((Integer i) -> -book().own(all().get(i).id())));
        float from = y;
        window(from, bottom);
        y -= scroll;
        for (int i : have) y = mine(i, name(i), x, y, width);
        end(x, from, width, bottom, y + scroll - from);
    }
}
