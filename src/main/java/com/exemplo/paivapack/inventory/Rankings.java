package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.BitsShop;
import com.exemplo.paivapack.core.Catalog;
import com.exemplo.paivapack.core.ForgeFlips;
import com.exemplo.paivapack.core.Improve;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Rarity;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.Board.Line;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** O que fazer na Forge e o que comprar com Bits, do que rende mais para o que rende menos. */
final class Rankings {
    private static final Pattern FORGE = Pattern.compile("(?:The )?Forge|Select Process|Confirm Process|Refine (?:Ore|Gemstones?)|Item Casting");
    private static final int SHOWN = 40;
    private static boolean perUse;

    private Rankings() { }

    static boolean forge(String title) { return FORGE.matcher(title).matches(); }

    static Board forge() {
        Prices prices = Market.prices();
        if (prices == null) return waiting("Forge");
        var answer = CoflPrices.ask(ForgeFlips.ADDRESS, json -> ForgeFlips.read(json, prices::bazaar));
        List<ForgeFlips.Flip> all = answer.value();
        if (all == null) return answer.state() == CoflPrices.State.WAITING ? waiting("Forge") : new Board("Forge", t("O SkyCofl não respondeu", "SkyCofl did not answer"), null, List.of());
        List<ForgeFlips.Flip> sorted = new ArrayList<>(all);
        if (perUse) sorted.sort(Comparator.comparingDouble(f -> -f.profit()));
        List<Line> lines = new ArrayList<>();
        for (ForgeFlips.Flip f : sorted.subList(0, Math.min(SHOWN, sorted.size()))) {
            List<Row> more = new ArrayList<>();
            f.parts().forEach((id, p) -> more.add(Row.of(ItemDrawer.name(id) + (p.count() > 1 ? "  " + Prices.format(p.count()) : ""), Prices.format(p.cost()))));
            more.add(Row.of(t("Custa fazer", "Costs"), Prices.format(f.cost())));
            more.add(Row.of(t("Vende por, já sem a taxa", "Sells for, after tax"), Prices.format(f.sell())));
            more.add(Row.of(t("Lucro por vez", "Profit each time"), Prices.format(f.profit()), Colors.READY));
            more.add(Row.of(t("Lucro por hora", "Profit per hour"), Prices.format(f.hourly()), Colors.READY));
            more.add(Row.of(t("Vendas por dia", "Sales per day"), Prices.format(f.perDay())));
            lines.add(item(f.id(), time(f.seconds()) + (f.hotm() > 0 ? "   HotM " + f.hotm() : ""), Prices.format(perUse ? f.profit() : f.hourly()), more, prices));
        }
        return new Board("Forge", perUse ? t("Lucro por vez, clique para ver por hora", "Profit each time, click for per hour") : t("Lucro por hora, clique para ver por vez", "Profit per hour, click for each time"),
                () -> perUse = !perUse, lines);
    }

    static Board bits(List<Slot> slots) {
        Prices prices = Market.prices();
        for (Slot s : slots) { // os preços desta página da loja, para o caso de terem mudado
            if (s.container instanceof Inventory || !s.hasItem()) continue;
            double cost = BitsShop.cost(SkyBlockItem.lore(s.getItem()));
            if (cost > 0 && s.getItem().getCount() >= 1) BitsShop.learn(SkyBlockItem.priceKey(s.getItem()), cost / s.getItem().getCount());
        }
        if (prices == null) return waiting("Bits");
        List<Line> lines = new ArrayList<>();
        for (BitsShop.Offer o : BitsShop.best(prices::of)) {
            lines.add(item(o.id(), Prices.format(o.bits()) + " Bits", Prices.format(o.each()), List.of(
                    Row.of(t("Vende por", "Sells for"), Prices.format(o.coins())),
                    Row.of(t("Moedas por Bit", "Coins per Bit"), Prices.format(o.each()), Colors.READY)), prices));
        }
        return new Board("Bits", t("Moedas que cada Bit vira na revenda", "Coins each Bit turns into when resold"), null, lines);
    }

    static Board waiting(String title) { return new Board(title, t("Buscando os preços", "Fetching prices"), null, List.of()); }

    static Line item(String id, String sub, String value, List<Row> more, Prices prices) {
        Catalog all = ItemDrawer.catalog();
        Catalog.Entry e = all == null ? null : all.get(id);
        String name = ItemDrawer.name(id);
        return new Line(id.startsWith("ENCHANTMENT_") ? new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ENCHANTED_BOOK) : ItemDrawer.of(id), name,
                Rarity.soft(e == null || e.tier().isEmpty() ? "COMMON" : e.tier()), sub, value, Colors.READY, more, Improve.market(prices, id, name));
    }

    static String time(double seconds) {
        long minutes = Math.round(seconds / 60);
        if (seconds < 60) return Math.round(seconds) + "s";
        long days = minutes / 1440;
        long hours = minutes / 60 % 24;
        String text = (days > 0 ? days + "d " : "") + (hours > 0 ? hours + "h " : "") + (minutes % 60 > 0 && days == 0 ? minutes % 60 + "min" : "");
        return text.strip();
    }
}
