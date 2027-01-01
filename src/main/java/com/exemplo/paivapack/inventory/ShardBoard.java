package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.paint.Kit;
import com.exemplo.paivapack.core.ShardSell;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Attributes;
import com.exemplo.paivapack.core.BoxWorth;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Rarity;
import com.exemplo.paivapack.core.ShardSale;
import com.exemplo.paivapack.core.ShardStock;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.ShardKeeper;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Ao lado da Hunting Box: o destino de cada shard do Safari, o valor da caixa e a fusão, um de cada vez. Só mostra: não vende nem troca nada. */
final class ShardBoard {
    enum View { SALE, VALUE, FUSION }

    private static final int CYAN = 0x55DDFF;
    private static final int AMBER = 0xFFCC66;

    private ShardBoard() { }

    /** @param fusion o painel do plano, ou nulo se ele está desligado */
    static Supplier<Board> of(Supplier<Board> fusion) {
        return () -> {
            if (!ShardKeeper.BOOK.ready()) return null;
            List<View> all = views(fusion != null);
            if (all.isEmpty()) return null;
            View now = now(all);
            View next = all.get((all.indexOf(now) + 1) % all.size());
            Runnable turn = all.size() == 1 ? null : () -> ShardKeeper.BOOK.change(b -> b.view = next.name());
            if (now != View.FUSION) return now == View.SALE ? sale(next, turn) : value(next, turn);
            Board plan = fusion.get(); // sempre lido: ele acompanha o shard embaixo do mouse
            if (plan == null || turn == null) return plan;
            List<Board.Line> lines = new ArrayList<>(plan.lines());
            lines.add(new Board.Line(null, see(next), Colors.DIM, "", "›", Colors.DIM, List.of(), null, null, turn));
            return new Board(plan.title(), plan.note(), plan.flip(), lines);
        };
    }

    private static List<View> views(boolean fusion) {
        List<View> all = new ArrayList<>();
        if (PaivaPack.config().shardSale) all.add(View.SALE);
        if (PaivaPack.config().boxValue) all.add(View.VALUE);
        if (fusion) all.add(View.FUSION);
        return all;
    }

    /** O que o jogador escolheu; sem escolha, o plano se há um, ou o primeiro ligado. */
    private static View now(List<View> all) {
        ShardStock.Book b = ShardKeeper.BOOK.get();
        for (View v : all) if (v.name().equals(b.view)) return v;
        return b.view.isEmpty() && b.pin != null && all.contains(View.FUSION) ? View.FUSION : all.getFirst();
    }

    private static String see(View next) {
        return switch (next) {
            case SALE -> t("Ver onde vender cada um", "See where to sell each one");
            case VALUE -> t("Ver o valor da caixa", "See the box value");
            case FUSION -> t("Ver a fusão de shards", "See shard fusion");
        };
    }

    /** O retrato do Bazar, se ainda serve para decidir. */
    private static Prices fresh() {
        Market.hurry();
        Prices p = Market.prices();
        return p != null && ShardSale.fresh(taken(p), System.currentTimeMillis()) ? p : null;
    }

    private static long taken(Prices p) { return p.updated() > 0 ? Math.min(p.updated(), Market.at()) : Market.at(); }

    private static Board sale(View next, Runnable turn) {
        ShardStock.Book b = ShardKeeper.BOOK.get();
        Prices p = Trade.alone() ? null : fresh();
        List<Board.Line> lines = new ArrayList<>();
        String title = t("Melhor destino", "Best use");
        if (Trade.alone()) lines.add(Board.Line.plain(t("Sem Bazar neste perfil", "No Bazaar on this profile"), "", Colors.DIM));
        else if (p == null) lines.add(Board.Line.plain(t("Preço indisponível", "Price unavailable"), "", Colors.DANGER));
        if (p == null) return new Board(title, turn == null ? "" : see(next), turn, lines);
        List<ShardSale.Row> rows = ShardSale.all(p, b.own);
        double average = rows.stream().filter(r -> r.choice() != null).mapToDouble(r -> r.choice().average()).findFirst().orElse(Double.NaN);
        lines.add(Board.Line.plain(t("Procura média do Safari", "Safari average demand"), Double.isNaN(average) ? t("incompleta", "incomplete") : SkyTime.number(average) + t("/sem", "/wk"), Colors.DIM));
        boolean others = false;
        for (ShardSale.Row r : rows) {
            if (r.own() <= 0 && !others) {
                others = true;
                lines.add(Board.Line.head(t("Que você não tem, por unidade", "You own none, per shard")));
            }
            lines.add(line(r, b, taken(p)));
        }
        return new Board(title, turn == null ? "" : see(next), turn, lines);
    }

    private static Board.Line line(ShardSale.Row r, ShardStock.Book b, long taken) {
        Attributes.Shard s = r.shard();
        ShardSale.Choice c = r.choice();
        String name = s.name() + (r.own() > 0 ? " x" + r.own() : "");
        int tint = Rarity.soft(s.rarity());
        if (c == null) return new Board.Line(item(s), name, tint, t("Preço indisponível", "Price unavailable"), "", Colors.DIM, List.of(), "bz " + s.name());
        int color = switch (c.way()) { case OFFER -> Colors.READY; case SALVAGE -> CYAN; case INSTANT -> AMBER; };
        List<Row> more = new ArrayList<>();
        more.add(Row.of(t("Anunciar", "Sell offer"), Prices.format(c.offer()), c.way() == ShardSale.Way.OFFER ? color : Colors.WHITE));
        more.add(Row.of(t("Vender na hora", "Insta-sell"), Prices.format(c.instant()), c.way() == ShardSale.Way.INSTANT ? color : Colors.WHITE));
        more.add(Row.of(t("Virar essência", "Salvage"), Prices.format(c.salvage()), c.way() == ShardSale.Way.SALVAGE ? color : Colors.WHITE));
        more.add(Row.of(t("Melhor, sem a taxa", "Best, after tax"), Prices.format(c.left()), Colors.WHITE));
        more.add(Row.of(t("Procura por semana", "Weekly demand"), Double.isNaN(c.weekly()) ? t("sem dado", "unknown") : SkyTime.number(c.weekly()), Colors.WHITE));
        if (!Double.isNaN(c.ratio())) more.add(Row.of(t("Contra a média", "Against average"), Math.round(c.ratio() * 100) + "%", Colors.WHITE));
        more.add(Row.of(t("Por quê", "Why"), why(c.why()), Colors.WHITE));
        more.add(Row.of(t("Quantidade", "Quantity"), sure(b, s.id()), Colors.WHITE));
        more.add(Row.of(t("Preço de", "Price from"), SkyTime.clock(System.currentTimeMillis() - taken) + t(" atrás", " ago"), Colors.WHITE));
        return new Board.Line(item(s), name, tint, way(c.way()) + ", " + demand(c.ratio()), Prices.format(c.best()), color, more, "bz " + s.name());
    }

    private static String way(ShardSale.Way way) {
        return switch (way) {
            case OFFER -> t("Anunciar", "Sell offer");
            case INSTANT -> t("Vender na hora", "Insta-sell");
            case SALVAGE -> t("Virar essência", "Salvage");
        };
    }

    private static String demand(double ratio) {
        if (Double.isNaN(ratio)) return t("procura sem dado", "demand unknown");
        return ratio < 0.5 ? t("procura baixa", "low demand") : ratio >= 1.5 ? t("procura alta", "high demand") : t("procura normal", "usual demand");
    }

    private static String why(ShardSale.Why why) {
        return switch (why) {
            case ESSENCE_WINS -> t("a essência vale mais", "essence is worth more");
            case SMALL_GAIN_MANY -> t("lote de mais de um dia, ganho pequeno", "over a day's demand, small gain");
            case SMALL_GAIN_SLOW -> t("procura baixa, ganho pequeno", "low demand, small gain");
            case QUICK -> t("quase o mesmo valor, sem esperar", "almost the same, no waiting");
            case OFFER_WINS -> t("anunciar rende bem mais", "the offer is worth the wait");
        };
    }

    private static String sure(ShardStock.Book b, String id) {
        return switch (b.sure(id, System.currentTimeMillis())) {
            case KNOWN -> t("vista na caixa", "seen in the box");
            case OLD -> t("vista há mais de um dia", "seen over a day ago");
            case GUESS -> t("incerta, abra a página dela", "uncertain, open its page");
            case UNKNOWN -> t("ainda não vista", "not seen yet");
        };
    }

    private static Board value(View next, Runnable turn) {
        ShardStock.Book b = ShardKeeper.BOOK.get();
        List<Board.Line> lines = new ArrayList<>();
        ShardStock stock = ShardKeeper.stock();
        boolean part = stock.pagesSeen() < stock.pagesOf() && System.currentTimeMillis() - b.whole > 600_000;
        if (stock.filtered()) lines.add(Board.Line.plain(t("Tire a pesquisa para contar tudo", "Clear the search to count all"), "", Colors.DANGER));
        else if (part) lines.add(Board.Line.plain(t("Páginas vistas", "Pages seen"), stock.pagesSeen() + "/" + stock.pagesOf(), Colors.DANGER));
        Prices p = Trade.alone() ? null : Market.prices();
        if (p == null) lines.add(Board.Line.plain(Trade.alone() ? t("Sem Bazar neste perfil", "No Bazaar on this profile") : t("Buscando os preços", "Fetching prices"), "", Colors.DIM));
        else {
            BoxWorth.Total all = BoxWorth.of(p, b.own, Attributes.byId());
            lines.add(Board.Line.plain(t("Anunciando tudo", "Offering it all"), Prices.format(all.offer()), Colors.READY));
            lines.add(Board.Line.plain(t("Depois da taxa", "After tax"), Prices.format(all.left()), Colors.WHITE));
            lines.add(Board.Line.plain(t("Vendendo na hora", "Selling now"), Prices.format(all.instant()), AMBER));
            if (PaivaPack.config().shardSell) lines.add(Board.Line.plain(t("Do melhor jeito", "The best way"), Prices.format(all.rows().stream().map(r -> ShardSell.of(p, r.shard().id(), r.shard().rarity(), r.own())).filter(java.util.Objects::nonNull).mapToDouble(ShardSell.Advice::best).sum()), Kit.GOLD));
            lines.add(Board.Line.plain(t("Com preço", "Priced"), all.rows().size() + "/" + (all.rows().size() + all.priceless().size()), Colors.WHITE));
            for (BoxWorth.Row r : all.rows()) {
                List<Row> more = List.of(Row.of(t("Anunciar", "Sell offer"), Prices.format(r.offer()), Colors.WHITE), Row.of(t("Vender na hora", "Insta-sell"), Prices.format(r.instant()), Colors.WHITE),
                        Row.of(t("Compradores", "Buyers"), r.deep() ? t("bastam para tudo", "enough for all") : t("não bastam, valor estimado", "not enough, estimate"), r.deep() ? Colors.WHITE : Colors.DANGER),
                        Row.of(t("Quantidade", "Quantity"), sure(b, r.shard().id()), Colors.WHITE));
                lines.add(new Board.Line(item(r.shard()), r.shard().name(), Rarity.soft(r.shard().rarity()), r.own() + " x " + Prices.format(r.offer() / r.own()) + way(p, r), Prices.format(r.offer()), Colors.WHITE, more, "bz " + r.shard().name()));
            }
            if (!all.priceless().isEmpty()) lines.add(Board.Line.head(t("Sem preço no Bazar", "No Bazaar price")));
            for (Attributes.Shard s : all.priceless()) lines.add(Board.Line.plain(s.name(), "" + b.own(s.id()), Colors.DIM));
        }
        return new Board(t("Valor da caixa", "Box value"), turn == null ? "" : see(next), turn, lines);
    }

    private static String way(Prices p, BoxWorth.Row r) {
        ShardSell.Advice a = PaivaPack.config().shardSell ? ShardSell.of(p, r.shard().id(), r.shard().rarity(), r.own()) : null;
        return a == null ? "" : switch (a.way()) {
            case OFFER -> ", sell offer";
            case INSTANT -> ", instasell";
            case ESSENCE -> t(", essência", ", salvage");
        };
    }

    private static ItemStack item(Attributes.Shard s) {
        ItemStack icon = ItemDrawer.of(s.id());
        return icon.is(Items.BARRIER) ? new ItemStack(Items.PRISMARINE_SHARD) : icon;
    }
}
