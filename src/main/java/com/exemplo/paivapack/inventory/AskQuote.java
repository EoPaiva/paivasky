package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Cofl;
import com.exemplo.paivapack.core.Estimate;
import com.exemplo.paivapack.core.ItemTag;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.RawCost;
import com.exemplo.paivapack.core.Reforges;
import com.exemplo.paivapack.core.Rivals;
import com.exemplo.paivapack.world.Texts;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/** Quanto pedir pelo item que está sendo posto à venda, contando o que há nele e quem vende um parecido. */
public final class AskQuote {
    private static final int PAGES = 3;
    private static final Rivals.Quote NOTHING = new Rivals.Quote(0, 0, 0, 0, 0, false);

    private AskQuote() { }

    /** Só na linha principal do jogo. Pode ser chamado de novo: o que já foi perguntado fica guardado. */
    public static Rivals.Quote of(ItemStack item) {
        Prices prices = Market.prices();
        String key = SkyBlockItem.priceKey(item);
        if (prices == null || key == null || key.isEmpty()) return NOTHING;
        ItemTag.Source source = SkyBlockItem.source(item);
        int level = Rivals.level(Texts.plain(item.getHoverName()));
        double lowest = prices.buy(key) * item.getCount();
        Estimate all = Estimate.of(source, Reforges.rarity(SkyBlockItem.lore(item)), prices);
        double full = all == null ? 0 : all.coins() * item.getCount();
        Rivals.Quote quote = new Rivals.Quote(lowest, full, craft(all) * item.getCount(), 0, level, false);
        if (!quote.special() || item.getCount() > 1 || !PaivaPack.config().coflPrices || !Cofl.known(key)) return quote;
        String me = Minecraft.getInstance().getUser().getProfileId().toString().replace("-", "");
        for (int page = 0; page < PAGES; page++) {
            CoflPrices.Answer<List<Rivals.Ask>> answer = CoflPrices.ask(Rivals.url(key, source, level, page), Rivals::read);
            List<Rivals.Ask> found = answer.value();
            if (found == null) return new Rivals.Quote(lowest, full, quote.craft(), 0, level, answer.state() == CoflPrices.State.WAITING);
            double best = Rivals.best(source, Reforges.rarity(SkyBlockItem.lore(item)), level, me, found, prices);
            if (best > 0) return new Rivals.Quote(lowest, full, quote.craft(), best, level, false);
            if (found.size() < Rivals.PAGE) break;
        }
        return quote;
    }

    /** Fabricar o item em vez de comprar, com as mesmas melhorias. Zero se ele não se fabrica ou se falta o preço de alguma peça. */
    private static double craft(Estimate all) {
        RawCost costs = Market.costs();
        if (all == null || costs == null) return 0;
        Estimate.Group base = all.groups().getFirst();
        RawCost.Cost made = costs.of(base.key());
        return made == null || made.unknown() > 0 ? 0 : all.coins() - base.coins() + made.coins();
    }
}
