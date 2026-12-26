package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Loans;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.TradeWatch;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.inventory.Board.Line;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.LoanWatch;
import com.exemplo.paivapack.world.Texts;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import java.util.function.Supplier;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Ao lado do menu de troca: quanto vale cada lado, quem sai ganhando e o que o outro tirou depois de mostrar. */
final class TradeGuard {
    /** A diferença que ainda é só variação de preço. */
    private static final double FAIR = 0.05;

    /** Mudar o tamanho da janela abre a mesma tela de novo: a memória é da troca, não da tela. */
    private static WeakReference<Object> trade = new WeakReference<>(null);
    private static TradeWatch watch = new TradeWatch();

    private TradeGuard() { }

    /** Nulo se o menu não é uma troca. */
    static Supplier<Board> board(ContainerScreen chest, String title) {
        String partner = TradeWatch.partner(title);
        if (partner == null) return null;
        if (trade.get() != chest.getMenu()) {
            trade = new WeakReference<>(chest.getMenu());
            watch = new TradeWatch();
        }
        TradeWatch mine = watch;
        return () -> read(chest, partner, mine);
    }

    private static Board read(ContainerScreen chest, String partner, TradeWatch watch) {
        Prices prices = Market.prices();
        TradeWatch.Side mine = side(chest, TradeWatch::mine, prices);
        TradeWatch.Side theirs = side(chest, TradeWatch::theirs, prices);
        for (String what : watch.look(theirs)) Alerts.show(partner + t(" tirou ", " removed ") + what, Colors.DANGER);
        List<Line> lines = new ArrayList<>();
        List<String> gone = watch.warnings();
        if (!gone.isEmpty()) {
            lines.add(Line.head(t("Saiu da troca, confira antes de aceitar", "Left the trade, check before accepting")));
            for (String what : gone) lines.add(Line.plain(what, t("tirou", "removed"), Colors.DANGER));
        }
        if (PaivaPack.config().loanBook) {
            long now = System.currentTimeMillis();
            List<Loans.Loan> open = LoanWatch.loans().all().stream().filter(l -> l.who.equalsIgnoreCase(partner)).toList();
            if (!open.isEmpty()) lines.add(Line.head(t("Empréstimos", "Loans")));
            for (Loans.Loan l : open) lines.add(Line.plain((l.mine ? t("Está com ", "Has your ") : t("Você deve ", "You owe ")) + l.what(), Loans.ago(now - l.at), Colors.WHITE));
        }
        if (prices == null) return new Board(partner, t("Buscando os preços", "Fetching prices"), null, lines);
        double gain = theirs.worth() - mine.worth();
        boolean fair = Math.abs(gain) <= FAIR * Math.max(theirs.worth(), mine.worth());
        // O saldo vem antes das listas: com muitos itens elas passam para a outra página
        if (mine.worth() + theirs.worth() > 0) {
            lines.addFirst(Line.plain(fair ? t("Troca justa", "Fair trade") : gain > 0 ? t("Você ganha", "You gain") : t("Você perde", "You lose"),
                    Prices.format(Math.abs(gain)), fair ? Colors.WHITE : gain > 0 ? Colors.READY : Colors.DANGER));
        }
        if (PaivaPack.config().tradeOffers) offers(lines, mine, theirs);
        side(lines, t("Você recebe", "You get"), theirs);
        side(lines, t("Você dá", "You give"), mine);
        return new Board(partner, t("Pelos preços de agora", "At current prices"), null, lines);
    }

    /** Quem compra direto de outro jogador paga menos que na AH: os três descontos de costume, e onde está a oferta de agora. */
    private static void offers(List<Line> lines, TradeWatch.Side mine, TradeWatch.Side theirs) {
        List<TradeWatch.Offer> all = TradeWatch.offers(theirs);
        if (all.isEmpty() || mine.worth() > mine.coins()) return;
        lines.add(Line.head(t("Quanto oferecer", "What to offer")));
        for (TradeWatch.Offer o : all) lines.add(Line.plain("-" + o.below() + "%", Prices.format(o.coins()), Colors.WHITE));
        int below = TradeWatch.below(mine, theirs);
        if (below != TradeWatch.NO_OFFER) lines.add(Line.plain(t("Sua oferta", "Your offer"), (below > 0 ? "-" : "+") + Math.abs(below) + "%", below > 0 ? Colors.READY : Colors.DANGER));
    }

    private static void side(List<Line> lines, String name, TradeWatch.Side side) {
        lines.add(Line.head(name));
        if (side.coins() > 0) lines.add(Line.plain(t("Moedas", "Coins"), Prices.format(side.coins()), Colors.WHITE));
        for (TradeWatch.Thing thing : side.things()) {
            lines.add(Line.plain((thing.count() > 1 ? thing.count() + "x " : "") + thing.name(), thing.worth() > 0 ? Prices.format(thing.worth()) : t("sem preço", "no price"),
                    thing.worth() > 0 ? Colors.WHITE : Colors.DIM));
        }
        lines.add(Line.plain("Total" + (side.unknown() > 0 ? t(", sem os sem preço", ", unpriced left out") : ""), Prices.format(side.worth()), Colors.WHITE));
    }

    private static TradeWatch.Side side(ContainerScreen chest, IntPredicate place, Prices prices) {
        List<TradeWatch.Thing> things = new ArrayList<>();
        double coins = 0;
        List<Slot> slots = chest.getMenu().slots;
        for (int i = 0; i < Math.min(36, slots.size()); i++) {
            ItemStack item = slots.get(i).getItem();
            if (!place.test(i) || item.isEmpty()) continue;
            double lump = TradeWatch.coins(SkyBlockItem.lore(item));
            coins += lump;
            if (lump > 0) continue;
            String name = Texts.plain(item.getHoverName()).strip();
            // Sem número próprio, só é o mesmo item se tudo o que está guardado nele for igual
            String own = SkyBlockItem.tag(item).getStringOr("uuid", "");
            String price = SkyBlockItem.priceKey(item);
            double each = prices == null || price == null ? 0 : Math.max(prices.of(price), EstimatePanel.worth(item, prices));
            things.add(new TradeWatch.Thing(own.isEmpty() ? name + "|" + SkyBlockItem.tag(item) : own, name, item.getCount(), each * item.getCount()));
        }
        return new TradeWatch.Side(things, coins);
    }
}
