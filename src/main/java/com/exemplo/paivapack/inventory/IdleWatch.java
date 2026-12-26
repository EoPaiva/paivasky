package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.Profile;
import com.exemplo.paivapack.core.Idle;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.world.Purse;
import com.exemplo.paivapack.world.SkyBlock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/** Anota o que o jogador leva com ele e diz o que está guardado sem uso. */
public final class IdleWatch {
    /** @param item um deles, para o ícone e a descrição @param page a mochila onde está o primeiro */
    public record Parked(Idle.Item idle, ItemStack item, String page) { }

    private static final long EVERY = 5000;
    private static long looked;

    private IdleWatch() { }

    public static void register() {
        SkyBlock.onRead(() -> {
            long now = System.currentTimeMillis();
            var player = Minecraft.getInstance().player;
            if (!PaivaPack.config().idleItems || player == null || Profile.id() == null || now - looked < EVERY) return;
            looked = now;
            for (ItemStack i : player.getInventory()) {
                String key = i.isEmpty() ? null : SkyBlockItem.priceKey(i);
                if (key != null) Idle.used(Notes.book(), key, Purse.today());
            }
            var stored = stored();
            if (!stored.isEmpty()) Idle.stored(Notes.book(), stored.keySet(), Purse.today());
        });
    }

    private record Kept(ItemStack item, String page, long count) { }

    private static Map<String, Kept> stored = Map.of();
    private static int version = -1;

    /** Pelo código do preço; só é contado de novo quando uma mochila muda. */
    private static Map<String, Kept> stored() {
        if (version == StoragePreview.version()) return stored;
        Map<String, Kept> all = new HashMap<>();
        StoragePreview.all().forEach((page, items) -> {
            for (ItemStack i : items) {
                String key = i.isEmpty() ? null : SkyBlockItem.priceKey(i);
                if (key == null || SkyBlockItem.lore(i).stream().anyMatch(l -> l.contains("Soulbound"))) continue; // não dá para vender
                all.merge(key, new Kept(i, page, i.getCount()), (a, b) -> new Kept(a.item, a.page, a.count + b.count));
            }
        });
        version = StoragePreview.version();
        return stored = all;
    }

    public static boolean knowsAny() { return !stored().isEmpty(); }

    public static List<Parked> list(int days) {
        Prices prices = Market.prices();
        if (prices == null) return List.of();
        Map<String, Kept> here = stored();
        Map<String, Long> have = new HashMap<>();
        here.forEach((key, kept) -> have.put(key, kept.count));
        List<Parked> all = new ArrayList<>();
        for (Idle.Item i : Idle.list(Notes.book(), have, prices::of, Purse.today(), days)) all.add(new Parked(i, here.get(i.id()).item, here.get(i.id()).page));
        return all;
    }
}
