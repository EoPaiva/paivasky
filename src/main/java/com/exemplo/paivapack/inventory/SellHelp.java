package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.BinPrice;
import com.exemplo.paivapack.core.Election;
import com.exemplo.paivapack.core.PaidBook;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Rivals;
import com.exemplo.paivapack.inventory.Board.Line;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.Mayor;
import com.exemplo.paivapack.world.Texts;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.world.item.ItemStack;

/** Ao criar um leilão BIN: quanto pedir e quanto sobra depois das taxas. O clique só copia o número; quem escreve o preço é o jogador. */
final class SellHelp {
    static final String TITLE = "Create BIN Auction";
    private static final int ITEM = 13;
    /** O que foi posto no item só aparece se muda o valor. */
    private static final double MATTERS = 1.02;
    private static long copied;

    private SellHelp() { }

    static Supplier<Board> board(ContainerScreen chest) {
        copied = 0;
        return () -> read(chest.getMenu().getSlot(ITEM).getItem());
    }

    private static Board read(ItemStack item) {
        Prices prices = Market.prices();
        if (prices == null || !SkyBlockItem.isReal(item)) return null;
        double lowest = prices.of(SkyBlockItem.priceKey(item)) * item.getCount();
        double full = EstimatePanel.worth(item, prices) * item.getCount();
        if (lowest <= 0) return null;
        Election now = Mayor.now(false);
        boolean derpy = now != null && now.mayor().name().equals("Derpy");
        List<Line> lines = new ArrayList<>();
        lines.add(new Line(item, Texts.plain(item.getHoverName()), Colors.WHITE, t("menor preço à venda", "lowest price on sale"), Prices.format(lowest), Colors.WHITE, List.of(), null));
        offer(lines, t("Um a menos que o menor", "One under the lowest"), BinPrice.under(lowest), derpy);
        Rivals.Quote quote = AskQuote.of(item);
        if (quote.similar() > 1) offer(lines, t("Um a menos que um parecido", "One under a similar one"), BinPrice.under(quote.similar()), derpy);
        double better = BinPrice.better(BinPrice.under(lowest), derpy);
        if (better > 0) offer(lines, t("Sobra mais pedindo menos", "Ask less, keep more"), better, derpy);
        PaidBook.Paid paid = Paid.of(item);
        if (paid != null) offer(lines, t("Para não perder: você pagou ", "To break even: you paid ") + Prices.format(paid.coins()), BinPrice.even(paid.coins(), derpy), derpy);
        if (full > lowest * MATTERS) offer(lines, t("Com tudo que foi posto", "With everything applied"), Math.floor(full), derpy);
        return new Board(t("Quanto pedir", "What to ask"), copied > 0 ? t("Copiado: ", "Copied: ") + whole(copied) : t("Clique no preço para copiar", "Click a price to copy it"), null, lines);
    }

    private static void offer(List<Line> lines, String title, double price, boolean derpy) {
        lines.add(Line.head(title));
        lines.add(new Line(null, t("Pedir", "Ask"), 0, "", whole(price), Colors.WHITE, List.of(), null, null, () -> {
            copied = (long) price;
            Minecraft.getInstance().keyboardHandler.setClipboard("" + copied);
        }));
        lines.add(Line.plain(t("Taxas", "Fees"), "-" + Prices.format(BinPrice.listing(price) + BinPrice.claiming(price, derpy)), Colors.DIM));
        lines.add(Line.plain(t("Sobra, sem a do tempo", "Left, before the time fee"), Prices.format(BinPrice.left(price, derpy)), Colors.READY));
    }

    private static String whole(double price) { return String.format(Locale.ROOT, "%,d", (long) price); }
}
