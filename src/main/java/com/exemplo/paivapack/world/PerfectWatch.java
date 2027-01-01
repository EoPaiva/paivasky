package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.ItemFacts;
import com.exemplo.paivapack.core.PerfectDrop;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Reconhece o Skeleton Master Chestplate perfeito quando ele entra no inventário, na dungeon. */
public final class PerfectWatch {
    private static final int EVERY = 5;
    /** O inventário chega aos poucos quando o jogador entra. */
    private static final long SETTLE = 3000;
    private static final PerfectDrop watch = new PerfectDrop();
    /** O que cada espaço tinha na última olhada: ler os dados de um item custa, e quase nenhum muda. */
    private static ItemStack[] last = {};
    private static long arrived;
    private static int ticks;

    private PerfectWatch() { }

    public static void register() {
        Config c = PaivaPack.config();
        SkyBlock.onLeave(() -> {
            arrived = 0;
            last = new ItemStack[0];
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (++ticks % EVERY == 0 && c.perfectDrop && mc.player != null && SkyBlock.inDungeon()) look(mc, System.currentTimeMillis());
        });
    }

    private static void look(Minecraft mc, long now) {
        if (arrived == 0) arrived = now;
        Inventory bag = mc.player.getInventory();
        if (last.length != bag.getContainerSize()) last = new ItemStack[bag.getContainerSize()];
        for (int i = 0; i < last.length; i++) {
            ItemStack item = bag.getItem(i);
            if (item == last[i]) continue;
            last[i] = item;
            if (item.isEmpty()) continue;
            CompoundTag tag = SkyBlockItem.tag(item);
            // Os itens antigos guardam a data escrita: para eles basta não ser zero
            long born = tag.contains("timestamp") ? tag.getLongOr("timestamp", 1) : 0;
            int floor = tag.getIntOr("item_tier", -1), boost = tag.getIntOr("baseStatBoostPercentage", 0);
            if (watch.falls(tag.getStringOr("id", ""), boost, tag.getStringOr("uuid", "") + "/" + born + "/" + floor, born, now - arrived >= SETTLE, now)) Activity.perfect(ItemFacts.quality(boost, floor));
        }
    }
}
