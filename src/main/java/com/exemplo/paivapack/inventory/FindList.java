package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.core.Attributes;
import com.exemplo.paivapack.core.Catalog;
import com.exemplo.paivapack.core.Enchants;
import com.exemplo.paivapack.core.Finder;
import com.exemplo.paivapack.core.Finds;
import com.exemplo.paivapack.core.Finds.Thing;
import com.exemplo.paivapack.core.Prices;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** O que dá para achar no Bazar e na AH, montado fora da linha do jogo e refeito quando os preços mudam. */
public final class FindList {
    /** @param names cada item pelo nome, em minúsculas */
    public record Ready(List<Thing> all, Map<String, Thing> names, Finder<Thing> finder, Prices prices, Catalog catalog) { }

    private static final Ready[] ready = new Ready[2];
    private static final Prices[] building = new Prices[2];

    private FindList() { }

    /** A lista mais nova que já está pronta; nulo enquanto a primeira não chega. Só na linha principal do jogo. */
    public static Ready of(boolean auction) {
        int at = auction ? 1 : 0;
        Prices prices = Market.prices();
        Catalog catalog = ItemDrawer.catalog();
        Ready now;
        synchronized (ready) { now = ready[at]; }
        if (prices == null || catalog == null || building[at] == prices || now != null && now.prices == prices && now.catalog == catalog) return now;
        building[at] = prices;
        Attributes.byId(); // lidos aqui, para as duas linhas nunca os lerem juntas
        Enchants.name("sharpness");
        Thread.ofVirtual().name("PaivaPack busca").start(() -> {
            List<Thing> all = auction ? Finds.auction(prices, catalog) : Finds.bazaar(prices, catalog);
            Ready fresh = new Ready(all, all.stream().collect(Collectors.toMap(t -> t.name().toLowerCase(java.util.Locale.ROOT), Function.identity(), (a, b) -> a)), Finds.finder(all), prices, catalog);
            synchronized (ready) { ready[at] = fresh; }
        });
        return now;
    }

    public static ItemStack icon(Thing t) {
        if (t.id().startsWith("ENCHANTMENT_")) return new ItemStack(Items.ENCHANTED_BOOK);
        ItemStack found = t.pet() ? PetPanel.find(t.name()) : ItemDrawer.of(t.id());
        if (!found.isEmpty() && !found.is(Items.BARRIER)) return found;
        return new ItemStack(t.pet() ? Items.BONE : t.id().startsWith("SHARD_") ? Items.PRISMARINE_SHARD : t.id().startsWith("ESSENCE_") ? Items.NETHER_STAR : t.id().startsWith("DYE_") ? Items.DYE.white() : Items.PAPER);
    }
}
