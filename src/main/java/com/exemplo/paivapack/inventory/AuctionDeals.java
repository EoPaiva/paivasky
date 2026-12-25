package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Deal;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.inventory.SlotMarks.Mark;
import com.exemplo.paivapack.inventory.SlotMarks.Source;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Na lista da casa de leilões, o que está barato em verde e o que está caro em vermelho. Só mostra: comprar é com o jogador. */
final class AuctionDeals implements Source {
    private static final Pattern LIST = Pattern.compile("Auctions Browser|Auctions: .*");
    private static final int KEPT = 300;

    /** A conta de cada item só é feita quando ele aparece ou quando os preços mudam. */
    private final Map<ItemStack, Mark> known = new IdentityHashMap<>();
    private Prices with;

    private AuctionDeals() { }

    static void register(Config c) { SlotMarks.add(title -> c.auctionDeals && is(title) ? new AuctionDeals() : null); }

    static boolean is(String title) { return LIST.matcher(title).matches(); }

    /** Quanto o item vale hoje, com o que foi posto nele; zero se ninguém o vende. */
    static double fair(ItemStack item, Prices prices) {
        String key = SkyBlockItem.priceKey(item);
        double lowest = prices.of(key);
        return Deal.worth(lowest, prices.average(key), lowest <= 0 ? 0 : EstimatePanel.worth(item, prices));
    }

    @Override
    public List<Mark> look(List<Slot> slots) {
        Prices prices = Market.prices();
        if (prices == null) return List.of();
        if (prices != with || known.size() > KEPT) known.clear();
        with = prices;
        List<Mark> marks = new ArrayList<>();
        for (Slot s : slots) {
            ItemStack item = s.getItem();
            if (s.container instanceof Inventory || !SkyBlockItem.isReal(item)) continue;
            Mark m = known.containsKey(item) ? known.get(item) : read(s.index, item, prices);
            known.put(item, m);
            if (m != null) marks.add(m.slot() == s.index ? m : Mark.text(s.index, m.text(), m.color(), m.strength()));
        }
        return marks;
    }

    private static Mark read(int slot, ItemStack item, Prices prices) {
        double price = Deal.price(SkyBlockItem.lore(item));
        double worth = price <= 0 ? 0 : fair(item, prices) * item.getCount();
        String text = Deal.text(price, worth);
        return text.isEmpty() ? null : Mark.text(slot, text, text.startsWith("-") ? Colors.READY : Colors.DANGER, Deal.great(price, worth) ? 0.7 : 0);
    }
}
