package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.PickupLog;
import com.exemplo.paivapack.core.Storage;
import com.exemplo.paivapack.world.MineProfit;
import com.exemplo.paivapack.world.Texts;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Tudo o que o jogador tem, contado pelo código do item: o que está com ele, nos sacks e nas mochilas já abertas. */
public final class Stash {
    private static final String SACK = "sack.";
    private static Map<String, Map<String, Long>> stored = Map.of();
    private static int storedAt = -1;

    private Stash() { }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (watched() && screen instanceof ContainerScreen chest && Storage.sack(Texts.plain(chest.getTitle()))) {
                ScreenEvents.remove(screen).register(s -> sack(chest));
            }
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !watched() || !Texts.plain(message).startsWith("[Sacks]")) return;
            for (PickupLog.Line line : MineProfit.sacks(message)) {
                String id = ItemDrawer.id(line.name());
                if (id != null) Notes.book().set(SACK + id, Math.max(0, inSacks(id) + line.amount()));
            }
        });
    }

    /** Alguma função que precisa saber o que há nos sacks está ligada. */
    private static boolean watched() {
        var c = PaivaPack.config();
        return c.craftGoals || c.visitorList || c.visitorBook || c.composterPlan;
    }

    private static void sack(ContainerScreen chest) {
        for (Slot s : chest.getMenu().slots) {
            if (s.container instanceof Inventory || !s.hasItem()) continue;
            List<String> lore = SkyBlockItem.lore(s.getItem());
            if (lore.stream().noneMatch(l -> l.strip().startsWith("Stored: "))) continue;
            String id = SkyBlockItem.id(s.getItem());
            if (id.isEmpty()) id = ItemDrawer.id(Texts.plain(s.getItem().getHoverName()));
            if (id != null) Notes.book().set(SACK + id, Storage.stored(lore));
        }
    }

    public static long inSacks(String id) { return Notes.book().get(SACK + id); }

    public static Map<String, Long> carried() {
        Map<String, Long> all = new HashMap<>();
        var player = Minecraft.getInstance().player;
        if (player != null) for (ItemStack i : player.getInventory()) count(i, all);
        return all;
    }

    private static void count(ItemStack item, Map<String, Long> to) {
        if (item.isEmpty()) return;
        String id = SkyBlockItem.id(item);
        if (!id.isEmpty()) to.merge(id, (long) item.getCount(), Long::sum);
    }

    /** Página por página; só é contado de novo quando uma mochila muda. */
    private static Map<String, Map<String, Long>> stored() {
        if (storedAt == StoragePreview.version()) return stored;
        Map<String, Map<String, Long>> pages = new LinkedHashMap<>();
        StoragePreview.all().forEach((page, items) -> {
            Map<String, Long> here = new HashMap<>();
            for (ItemStack i : items) count(i, here);
            pages.put(page, here);
        });
        storedAt = StoragePreview.version();
        stored = pages;
        return pages;
    }

    public static Map<String, Long> all() {
        Map<String, Long> all = carried();
        Notes.book().under(SACK).forEach((id, n) -> all.merge(id, n, Long::sum));
        for (Map<String, Long> page : stored().values()) page.forEach((id, n) -> all.merge(id, n, Long::sum));
        return all;
    }

    /** Em que lugares está, para o jogador ir buscar. */
    public static Map<String, Long> places(String id) {
        Map<String, Long> places = new LinkedHashMap<>();
        long here = carried().getOrDefault(id, 0L);
        if (here > 0) places.put(t("Com você", "With you"), here);
        if (inSacks(id) > 0) places.put("Sacks", inSacks(id));
        stored().forEach((page, items) -> { if (items.containsKey(id)) places.put(StoragePreview.label(page), items.get(id)); });
        return places;
    }
}
