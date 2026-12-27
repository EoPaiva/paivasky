package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.BazaarOrders.Order;
import com.exemplo.paivapack.core.BazaarOrders.Standing;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.FlipLog;
import com.exemplo.paivapack.core.Flips;
import com.exemplo.paivapack.core.Flips.Flip;
import com.exemplo.paivapack.core.Flips.Kind;
import com.exemplo.paivapack.core.Flips.Risk;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.inventory.Market;
import com.exemplo.paivapack.core.Recipes;
import com.exemplo.paivapack.core.ItemNames;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.inventory.Flipper;
import com.exemplo.paivapack.inventory.ItemDrawer;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.Purse;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/** O flipper: a lista do que rende, e ao lado o que fazer com o escolhido. As ordens abertas e o lucro ficam nas duas últimas abas. */
public final class FlipScreen extends InkScreen {
    private enum Page { ORDER, CRAFT, BOOK, NPC, SHOP, KAT, MINE, PROFIT }

    private static final int SHOWN = 100;
    private static Page page = Page.ORDER;
    private List<Flip> all = List.of();
    private List<Flip> shown = List.of();
    private List<Flip> from;
    private String filter;
    private String query = "";
    private String chosen;
    private boolean waiting;

    public FlipScreen() { super("PaivaSky", null); }

    private static String name(Page p) {
        return switch (p) {
            case ORDER -> t("Ordens", "Orders");
            case CRAFT -> t("Fabricar", "Craft");
            case BOOK -> t("Livros", "Books");
            case NPC -> t("Vender ao NPC", "Sell to NPC");
            case SHOP -> t("Loja do NPC", "NPC shop");
            case KAT -> "Kat";
            case MINE -> t("Minhas ordens", "My orders");
            case PROFIT -> t("Lucro", "Profit");
        };
    }

    private static String about(Page p) {
        return switch (p) {
            case ORDER -> t("Compre por ordem e venda por oferta.", "Buy with an order, sell with an offer.");
            case CRAFT -> t("Compre as peças, fabrique e venda. Exige a receita.", "Buy the parts, craft and sell. Needs the recipe.");
            case BOOK -> t("Junte livros iguais na bigorna até o nível que vale mais.", "Combine equal books in the anvil up to the level worth more.");
            case NPC -> t("O NPC paga mais que o Bazar cobra.", "The NPC pays more than the Bazaar asks.");
            case SHOP -> t("Compre no NPC e venda por oferta. Até 640 por dia.", "Buy from the NPC, sell with an offer. Up to 640 a day.");
            case KAT -> t("Compre o pet, deixe na Kat e venda. Contas para pets no nível 1.", "Buy the pet, leave it at Kat and sell it. Math for level 1 pets.");
            case MINE, PROFIT -> "";
        };
    }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 36) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        float base = top + (tall ? 84 : 42) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, "Flipper", margin, base, Colors.WHITE);
        money(w - margin, top, base);
        float y = base + (tall ? 46 : 32) * s;
        float x = margin;
        for (Page p : Page.values()) {
            if (p == Page.MINE) x += (wide ? 26 : 6) * s;
            String text = p == Page.MINE && !Flipper.orders().isEmpty() ? name(p) + " " + Flipper.orders().size() : name(p);
            x = word("page:" + p, text, x, y, p == page, () -> turn(p)) + (wide ? 26 : 18) * s;
        }
        float bottom = h - (tall ? 72 : 36) * s;
        float from = y + (tall ? 30 : 14) * s;
        if (page == Page.MINE) mine(margin, from + 30 * s, bottom);
        else if (page == Page.PROFIT) profit(margin, from + 30 * s, bottom, wide);
        else flips(margin, from, bottom, wide, tall);
        ink.text(Style.DETAIL.at(s), Style.DETAIL.at(s).fit(hint(), w - 2 * margin), margin, h - (tall ? 34 : 13) * s, Colors.argb(1, 0x8A8A8A));
    }

    private String hint() {
        if (page == Page.MINE) return t("Enter abre suas ordens no Bazar. O mod só mostra e avisa: comprar e vender é com você.", "Enter opens your Bazaar orders. The mod only shows and alerts: buying and selling is up to you.");
        if (page == Page.PROFIT) return t("Só entra o que você comprou e revendeu no Bazar. O que você mesmo juntou não conta.", "Only what you bought and resold on the Bazaar counts. What you gathered yourself does not.");
        boolean kat = page == Page.KAT;
        return t("Setas escolhem   Enter " + (kat ? "procura na AH" : "abre no Bazar") + "   C copia o preço   F favorita   G gráfico   Tab troca de aba   P procura",
                "Arrows pick   Enter " + (kat ? "searches the AH" : "opens the Bazaar") + "   C copies the price   F favourites   G chart   Tab changes page   P searches");
    }

    /** Quanto há para usar e quanto já rendeu, no canto de cima. */
    private void money(float right, float top, float base) {
        Type body = Style.BODY.at(s);
        long today = FlipLog.day(Notes.book(), Purse.today());
        String text = today == 0 ? "" : t("Hoje ", "Today ") + Flipper.signed(today);
        ink.text(body, text, right - body.width(text), top, Colors.argb(1, today < 0 ? Colors.DANGER : Colors.READY));
        double rate = Flipper.perHour();
        String hour = rate == 0 ? "" : Flipper.signed(rate) + t(" por hora", " per hour");
        ink.text(body, hour, right - body.width(hour), top + 24 * s, Colors.argb(1, Colors.DIM));
    }

    private void turn(Page p) {
        page = p;
        chosen = null;
        from = null;
        enter();
    }

    // ---- a lista ----

    private void load() {
        Flipper.Found found = Flipper.find(Kind.valueOf(page.name()));
        waiting = found == null || found.stale();
        if (found == null) return;
        if (!found.stale() || !found.flips().isEmpty()) all = found.flips();
        else if (from == null) all = List.of();
        Config c = PaivaPack.config();
        String key = query + c.flipSteady + c.flipStars.hashCode();
        if (from == all && key.equals(filter)) return;
        from = all;
        filter = key;
        String low = query.strip().toLowerCase(Locale.ROOT);
        List<Flip> kept = new ArrayList<>();
        for (Flip f : all) {
            boolean star = c.flipStars.contains(f.id());
            if (c.flipSteady && !f.steady() && !star && low.isEmpty()) continue; // o que se procura pelo nome aparece mesmo com aviso
            if (low.isEmpty() || ItemDrawer.name(f.id()).toLowerCase(Locale.ROOT).contains(low)) kept.add(f);
        }
        kept.sort(Comparator.comparing((Flip f) -> !c.flipStars.contains(f.id())).thenComparingDouble(f -> -f.hourly()));
        shown = kept.size() > SHOWN ? List.copyOf(kept.subList(0, SHOWN)) : kept;
        if (picked() == null) chosen = shown.isEmpty() ? null : shown.getFirst().id();
    }

    private Flip picked() {
        for (Flip f : shown) if (f.id().equals(chosen)) return f;
        return null;
    }

    private void flips(float margin, float y, float bottom, boolean wide, boolean tall) {
        load();
        Config c = PaivaPack.config();
        float x = margin;
        float high = 30 * s;
        String[] turns = page == Page.KAT ? new String[0] : new String[] {t("10 min", "10 min"), t("1 hora", "1 hour"), t("8 horas", "8 hours")};
        for (int i = 0; i < turns.length; i++) {
            int n = i;
            float width = pillWidth(turns[i]);
            if (pill("turn:" + i, turns[i], x, y, width, high, c.flipTurn == i, () -> set(() -> c.flipTurn = n))) tip(List.of(t("Quanto uma rodada pode demorar", "How long one round may take")));
            x += width + 8 * s;
        }
        if (turns.length > 0) x += 14 * s;
        if (page != Page.ORDER && page != Page.SHOP && page != Page.KAT) {
            String fast = t("Comprar na hora", "Buy instantly");
            if (pill("fast", fast, x, y, pillWidth(fast), high, c.flipFast, () -> set(() -> c.flipFast = !c.flipFast))) tip(List.of(t("Mais rápido e mais caro que por ordem", "Faster and dearer than with an order")));
            x += pillWidth(fast) + 8 * s;
        }
        String steady = t("Só preço estável", "Steady prices only");
        if (pill("steady", steady, x, y, pillWidth(steady), high, c.flipSteady, () -> set(() -> c.flipSteady = !c.flipSteady))) tip(List.of(t("Esconde o que está longe da média de 3 dias", "Hides what is far from the 3-day average")));
        x += pillWidth(steady) + 24 * s;
        float field = Math.min(210 * s, (w - margin - x - 24 * s) / 2);
        String budget = c.flipBudget > 0 ? Prices.format(c.flipBudget) : "";
        field("budget", budget, t("Usar: a bolsa, ", "Use: purse, ") + Prices.format(Flipper.purse()), x, y - 4 * s, field, 12, text -> set(() -> c.flipBudget = Math.max(0, Digits.amount(text))));
        field("search", query, t("Procurar item", "Search item"), x + field + 24 * s, y - 4 * s, field, 24, text -> query = text);

        float from = y + (tall ? 74 : 56) * s;
        float side = (wide ? 420 : 270) * s;
        float right = w - margin - side - (wide ? 80 : 34) * s;
        Flip f = picked();
        table(margin, from, f == null ? w - margin : right, bottom, wide);
        if (f != null) card(f, w - margin - side, from, side, bottom, tall);
    }

    private void set(Runnable change) {
        change.run();
        PaivaPack.config().save();
        from = null;
    }

    private void table(float x, float top, float right, float bottom, boolean wide) {
        Type label = Style.LABEL.at(s);
        Type body = Style.BODY.at(s);
        Type value = Style.VALUE.at(s);
        if (shown.isEmpty()) {
            String text = waiting ? t("Fazendo as contas", "Doing the math") : Flipper.budget() <= 0 ? t("Sua bolsa está vazia. Escreva em cima quanto quer usar.", "Your purse is empty. Type above how much to use.")
                    : t("Nada rende com essas escolhas agora.", "Nothing pays with these choices right now.");
            ink.text(Style.ROW.at(s), text, x, top + 10 * s, Colors.argb(1, Colors.WHITE));
            furthest = 0;
            return;
        }
        float hourly = right;
        float each = hourly - (wide ? 150 : 112) * s;
        float margin = each - (wide ? 130 : 100) * s;
        head(label, t("Até, por hora", "Up to, per hour"), hourly, top);
        head(label, t("Cada um", "Each"), each, top);
        head(label, t("Ganho", "Gain"), margin, top);
        ink.text(label, label.fit(about(page), margin - 70 * s - x), x, top, Colors.argb(1, Colors.DIM));
        float start = top + 12 * s;
        float step = 42 * s;
        float content = shown.size() * step;
        furthest = Math.max(0, content - (bottom - start));
        window(start, bottom);
        int first = (int) (scroll / step);
        Config c = PaivaPack.config();
        for (int i = first; i < shown.size(); i++) {
            float y = start + i * step - scroll;
            if (y > bottom) break;
            Flip f = shown.get(i);
            float in = arrive((i - first) * 2);
            boolean mine = f.id().equals(chosen);
            boolean over = spot("flip:" + f.id(), x - 8 * s, y, right - x + 8 * s, step, () -> chosen = f.id());
            ink.fade(in);
            if (mine) ink.rect(x - 14 * s, y + 9 * s, 2 * s, step - 18 * s, 0xFFFFFFFF);
            item(icon(f.id()), x, y + 7 * s, 28 * s, false);
            float mid = y + 26 * s;
            String name = body.fit(name(f.id()), margin - x - 130 * s);
            ink.text(body, name, x + 42 * s, mid, Colors.argb(1, mine || over ? Colors.WHITE : 0xDADADA));
            float after = x + 42 * s + body.width(name) + 12 * s;
            if (c.flipStars.contains(f.id())) {
                ink.dot(after + 3 * s, mid - 5 * s, 3 * s, Colors.argb(1, Flipper.GOLD));
                after += 14 * s;
            }
            if (!f.steady()) ink.dot(after + 3 * s, mid - 5 * s, 3 * s, Colors.argb(1, Colors.DANGER));
            cell(body, percent(f.margin()), margin, mid, Colors.DIM);
            cell(body, f.each() < 100 ? String.valueOf(Flips.tidy(f.each())) : Prices.format(f.each()), each, mid, 0xDADADA);
            cell(value, Prices.format(f.hourly()), hourly, mid, Colors.READY);
        }
        ink.fade(1);
        noWindow();
        rail(right + 14 * s, start, bottom, content);
    }

    private static ItemStack icon(String id) {
        return id.startsWith("ENCHANTMENT_") ? new ItemStack(net.minecraft.world.item.Items.ENCHANTED_BOOK) : ItemDrawer.of(id);
    }

    private void head(Type type, String text, float right, float y) { ink.text(type, text, right - type.width(text), y, Colors.argb(1, Colors.DIM)); }

    private void cell(Type type, String text, float right, float y, int color) { ink.text(type, text, right - type.width(text), y, Colors.argb(1, color)); }

    /** Um pet leva a raridade no nome: é ela que muda o preço. */
    private static String name(String id) {
        return id.startsWith("PET-") ? ItemDrawer.name(id) + " " + ItemNames.of(id.substring(id.lastIndexOf('-') + 1)) : ItemDrawer.name(id);
    }

    private static String where(String id) {
        Prices prices = Market.prices();
        return prices != null && prices.bazaar(id) ? t("Clique: abrir no Bazar", "Click: open on the Bazaar") : t("Clique: procurar na AH", "Click: search the AH");
    }

    private static String percent(double part) { return part >= 10 ? Math.round(part) + "x" : String.format(Locale.ROOT, part < 0.1 ? "%.1f%%" : "%.0f%%", part * 100); }

    // ---- o escolhido ----

    private void card(Flip f, float x, float y, float width, float bottom, boolean tall) {
        Type hero = (tall ? Style.HERO : Style.MARK).at(s);
        Type row = Style.ROW.at(s);
        item(icon(f.id()), x, y - 12 * s, 34 * s, false);
        ink.text(row, row.fit(name(f.id()), width - 48 * s), x + 48 * s, y + 11 * s, 0xFFFFFFFF);
        y += (tall ? 72 : 52) * s;
        ink.text(hero, "+" + Prices.format(f.profit()), x, y, Colors.argb(1, Colors.READY));
        y += 24 * s;
        ink.text(Style.LABEL.at(s), t("lucro da rodada, já sem a taxa, em ", "profit of the round, after tax, in ") + time(f.hours()), x, y, Colors.argb(1, Colors.DIM));
        y += (tall ? 36 : 25) * s;
        if (f.buyAt() > 0) y = line(f.kind() == Kind.SHOP ? t("Compre no NPC por", "Buy from the NPC at") : t("Ordem de compra a", "Buy order at"), Flipper.coins(f.buyAt()), Colors.WHITE, x, y, width);
        else y = line(t("Custa cada um", "Costs each"), Prices.format(f.cost()), Colors.WHITE, x, y, width);
        y = line(f.kind() == Kind.NPC ? t("O NPC paga", "The NPC pays") : f.kind() == Kind.KAT ? t("Venda por", "Sell for") : t("Oferta de venda a", "Sell offer at"), Flipper.coins(f.sellAt()), Colors.WHITE, x, y, width);
        if (f.kind() != Kind.KAT) y = line(t("Quantidade", "Amount"), SkyTime.number(f.amount()), Colors.WHITE, x, y, width);
        if (f.kind() != Kind.KAT) y = line(t("Você põe", "You put in"), Prices.format(f.invest()), Colors.WHITE, x, y, width);
        float foot = bottom - 80 * s;
        int parts = 0;
        for (Flips.Part p : f.parts()) {
            if (y + 26 * s > foot || ++parts > 5) break;
            if (parts == 1) y += 6 * s;
            if (p.id().equals(Recipes.COIN)) {
                y = line(f.kind() == Kind.KAT ? t("Moedas para a Kat", "Coins for Kat") : t("Moedas", "Coins"), Prices.format(p.each() * p.amount() * f.amount()), Colors.DIM, x, y, width);
                continue;
            }
            boolean over = spot("part:" + p.id(), x, y - 18 * s, width, 26 * s, () -> open(f, p.id()));
            if (over) tip(List.of(where(p.id())));
            y = line((p.id().startsWith("PET-") ? "" : SkyTime.number(Math.ceil(p.amount() * f.amount())) + "  ") + name(p.id()), Prices.format(p.each() * p.amount() * f.amount()), over ? Colors.WHITE : Colors.DIM, x, y, width);
        }
        for (Risk r : Risk.values()) {
            if (!f.risks().contains(r) || y + 20 * s > foot) continue;
            for (String text : Style.DETAIL.at(s).wrap(risk(r), width)) {
                ink.text(Style.DETAIL.at(s), text, x, y + 2 * s, Colors.argb(1, r == Risk.SLOW ? Flipper.GOLD : Colors.DANGER));
                y += 19 * s;
            }
        }
        float at = bottom - 68 * s;
        String go = f.kind() == Kind.KAT ? t("Procurar na AH", "Search the AH") : t("Abrir no Bazar", "Open on Bazaar");
        pill("open", go, x, at, pillWidth(go), 32 * s, true, () -> open(f, first(f)));
        String copy = t("Copiar preço", "Copy price");
        pill("copy", copy, x + pillWidth(go) + 8 * s, at, pillWidth(copy), 32 * s, false, () -> copy(f));
        float next = word("star", PaivaPack.config().flipStars.contains(f.id()) ? t("Tirar dos favoritos", "Remove favourite") : t("Favoritar", "Favourite"), x, bottom - 6 * s, false, () -> star(f)) + 22 * s;
        next = word("chart", t("Gráfico", "Chart"), next, bottom - 6 * s, false, () -> chart(f)) + 22 * s;
        if (f.kind() == Kind.CRAFT) word("recipe", t("Receita", "Recipe"), next, bottom - 6 * s, false, () -> recipe(f));
    }

    private static String risk(Risk r) {
        return switch (r) {
            case INFLATED -> t("Bem acima da média de 3 dias: pode cair antes de você vender.", "Far above the 3-day average: it may drop before you sell.");
            case FALLING -> t("Bem abaixo da média de 3 dias: o preço está caindo.", "Far below the 3-day average: the price is falling.");
            case SLOW -> t("Vende menos de um por hora.", "Sells less than one per hour.");
            case WIDE -> t("A diferença é grande demais: costuma sumir quando você entra.", "The gap is too wide: it tends to vanish once you join.");
        };
    }

    private float line(String label, String value, int color, float x, float y, float width) {
        Type name = Style.BODY.at(s);
        Type number = Style.VALUE.at(s);
        ink.text(name, name.fit(label, width - number.width(value) - 12 * s), x, y, Colors.argb(1, Colors.DIM));
        ink.text(number, value, x + width - number.width(value), y, Colors.argb(1, color));
        return y + 26 * s;
    }

    static String time(double hours) {
        long minutes = Math.max(1, Math.round(hours * 60));
        return minutes < 60 ? minutes + " min" : minutes < 48 * 60 ? minutes / 60 + "h" + (minutes % 60 == 0 ? "" : String.format(Locale.ROOT, "%02d", minutes % 60)) : minutes / 1440 + t(" dias", " days");
    }

    private static String first(Flip f) { return f.parts().isEmpty() ? f.id() : f.parts().getFirst().id(); }

    private void open(Flip f, String id) {
        onClose();
        Flipper.start(f, id);
    }

    private void copy(Flip f) {
        String price = String.format(Locale.ROOT, "%.1f", f.buyAt() > 0 && f.kind() != Kind.SHOP ? f.buyAt() : f.sellAt());
        minecraft.keyboardHandler.setClipboard(price);
        Alerts.quiet(t("Copiado: ", "Copied: ") + price);
    }

    private void star(Flip f) {
        Config c = PaivaPack.config();
        if (!c.flipStars.remove(f.id())) c.flipStars.add(f.id());
        c.save();
    }

    private void chart(Flip f) { minecraft.gui.setScreen(new ItemScreen(this, f.id(), ItemStack.EMPTY)); }

    private void recipe(Flip f) {
        onClose();
        KeyCommands.send("viewrecipe " + f.id());
    }

    // ---- as ordens e o lucro ----

    private void mine(float x, float top, float bottom) {
        List<Order> orders = Flipper.orders();
        float right = w - x;
        if (orders.isEmpty()) {
            empty(t("Nenhuma ordem aberta", "No open orders"), t("As que você fizer entram aqui sozinhas. As antigas entram quando você abrir suas ordens no Bazar.", "New ones show up here by themselves. Older ones do when you open your Bazaar orders."), x, top);
            return;
        }
        Type label = Style.LABEL.at(s);
        Type body = Style.BODY.at(s);
        Type value = Style.VALUE.at(s);
        float state = right;
        float left = state - 190 * s;
        float price = left - 130 * s;
        head(label, t("Situação", "Status"), state, top);
        head(label, t("Acaba em", "Done in"), left, top);
        head(label, t("Preço", "Price"), price, top);
        float start = top + 12 * s;
        float step = 48 * s;
        furthest = Math.max(0, orders.size() * step - (bottom - start - 50 * s));
        window(start, bottom - 50 * s);
        for (int i = 0; i < orders.size(); i++) {
            float y = start + i * step - scroll;
            Order o = orders.get(i);
            Standing now = Flipper.standing(o);
            ink.fade(arrive(i * 2));
            item(icon(o.id()), x, y + 9 * s, 28 * s, false);
            float mid = y + 27 * s;
            boolean over = spot("order:" + i, x, y, right - x, step, () -> bazaar(o.id()));
            String text = (o.sell() ? t("Venda  ", "Sell  ") : t("Compra  ", "Buy  ")) + SkyTime.number(o.amount()) + "  " + ItemDrawer.name(o.id());
            ink.text(body, body.fit(text, price - x - 150 * s), x + 44 * s, mid, Colors.argb(1, over ? Colors.WHITE : 0xDADADA));
            cell(body, Flipper.coins(o.price()), price, mid, Colors.DIM);
            double hours = Flipper.hours(o);
            cell(body, now == Standing.READY ? "" : hours > 24 * 7 ? t("mais de 7 dias", "over 7 days") : time(hours), left, mid, Colors.DIM);
            cell(value, Flipper.word(now), state, mid, Flipper.color(now));
            bar(x, y + 42 * s, right - x, o.filled() / 100F, Flipper.color(now), 0.6);
        }
        ink.fade(1);
        noWindow();
        String open = t("Abrir no Bazar", "Open on Bazaar");
        pill("orders", open, x, bottom - 32 * s, pillWidth(open), 32 * s, true, this::openOrders);
    }

    private void empty(String text, String more, float x, float y) {
        furthest = 0;
        ink.text(Style.ROW.at(s), text, x, y, 0xFFFFFFFF);
        Type body = Style.BODY.at(s);
        y += 32 * s;
        for (String l : body.wrap(more, Math.min(w - 2 * x, 640 * s))) {
            ink.text(body, l, x, y, Colors.argb(1, Colors.DIM));
            y += 24 * s;
        }
    }

    private void openOrders() {
        onClose();
        KeyCommands.send(Flipper.ORDERS);
    }

    private void bazaar(String id) {
        onClose();
        Flipper.go(id);
    }

    private void profit(float x, float top, float bottom, boolean wide) {
        var book = Notes.book();
        List<FlipLog.Line> items = FlipLog.items(book);
        List<FlipLog.Line> stock = FlipLog.stock(book);
        if (items.isEmpty() && stock.isEmpty()) {
            empty(t("Nenhum flip ainda", "No flips yet"), t("Compre algo no Bazar e venda de novo. O lucro de verdade aparece aqui quando você pegar as moedas.", "Buy something on the Bazaar and sell it again. The real profit shows up here when you claim the coins."), x, top);
            return;
        }
        float side = (wide ? 380 : 250) * s;
        long total = FlipLog.total(book);
        Type hero = Style.HERO.at(s);
        ink.text(Style.LABEL.at(s), t("Desde sempre", "All time"), x, top, Colors.argb(1, Colors.DIM));
        float y = top + 40 * s;
        ink.text(hero, Flipper.signed(total), x, y, Colors.argb(1, total < 0 ? Colors.DANGER : Colors.READY));
        y += 38 * s;
        long today = Purse.today();
        long week = 0;
        long best = 1;
        for (int i = 0; i < 7; i++) {
            long day = FlipLog.day(book, today - i);
            week += day;
            best = Math.max(best, Math.abs(day));
        }
        y = line(t("Hoje", "Today"), Flipper.signed(FlipLog.day(book, today)), Colors.WHITE, x, y, side);
        y = line(t("Últimos 7 dias", "Last 7 days"), Flipper.signed(week), Colors.WHITE, x, y, side);
        y = line(t("Comprado e ainda não vendido", "Bought and not sold yet"), Prices.format(stock.stream().mapToLong(FlipLog.Line::coins).sum()), Colors.WHITE, x, y, side);
        double kept = FlipLog.kept(book);
        if (kept >= 0) y = line(t("Veio do lucro previsto", "Of the expected profit"), Math.round(kept * 100) + "%", kept < 0.7 ? Colors.DANGER : Colors.WHITE, x, y, side);
        y += 12 * s;
        for (int i = 6; i >= 0 && y < bottom - 8 * s; i--) { // um traço por dia, o de hoje embaixo
            long day = FlipLog.day(book, today - i);
            bar(x, y, side, Math.abs(day) / (float) best, day < 0 ? Colors.DANGER : Colors.READY, i == 0 ? 1 : 0.55);
            y += 12 * s;
        }
        float at = x + side + (wide ? 100 : 44) * s;
        float right = w - x;
        Type body = Style.BODY.at(s);
        float step = 40 * s;
        ink.text(Style.LABEL.at(s), t("O que mais rendeu", "What paid the most"), at, top, Colors.argb(1, Colors.DIM));
        float start = top + 12 * s;
        furthest = Math.max(0, items.size() * step - (bottom - start));
        window(start, bottom);
        for (int i = 0; i < items.size(); i++) {
            FlipLog.Line l = items.get(i);
            float line = start + i * step - scroll;
            if (line > bottom) break;
            ink.fade(arrive(i * 2));
            item(icon(l.id()), at, line + 6 * s, 28 * s, false);
            String coins = Flipper.signed(l.coins());
            boolean over = spot("item:" + l.id(), at, line, right - at, step, () -> minecraft.gui.setScreen(new ItemScreen(this, l.id(), ItemStack.EMPTY)));
            ink.text(body, body.fit(ItemDrawer.name(l.id()), right - at - 170 * s), at + 42 * s, line + 25 * s, Colors.argb(1, over ? Colors.WHITE : 0xDADADA));
            cell(Style.VALUE.at(s), coins, right, line + 25 * s, l.coins() < 0 ? Colors.DANGER : Colors.READY);
        }
        ink.fade(1);
        noWindow();
    }

    // ---- teclas ----

    @Override
    protected void typed(String text) { if ("search".equals(typing)) query = text; }

    @Override
    protected boolean key(int key) {
        Flip f = page == Page.MINE || page == Page.PROFIT ? null : picked();
        boolean enter = key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER;
        if (key == GLFW.GLFW_KEY_TAB) turn(Page.values()[(page.ordinal() + 1) % Page.values().length]);
        else if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_7) turn(Page.values()[key - GLFW.GLFW_KEY_1]);
        else if (enter && page == Page.MINE) openOrders();
        else if (key == GLFW.GLFW_KEY_P && page != Page.MINE && page != Page.PROFIT) {
            focus(query, 24, text -> query = text);
            typing = "search";
        }
        else if (f == null) return false;
        else if (enter) open(f, first(f));
        else if (key == GLFW.GLFW_KEY_C) copy(f);
        else if (key == GLFW.GLFW_KEY_F) star(f);
        else if (key == GLFW.GLFW_KEY_G) chart(f);
        else if (key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_UP) {
            int at = Math.clamp(shown.indexOf(f) + (key == GLFW.GLFW_KEY_DOWN ? 1 : -1), 0, shown.size() - 1);
            chosen = shown.get(at).id();
            float step = 42 * s;
            float seen = h * 0.45F;
            scrollTo = Math.clamp(scrollTo, (at + 1) * step - seen, at * step);
        } else return false;
        return true;
    }
}
