package com.exemplo.paivapack.world;

import com.exemplo.paivapack.core.Daggers;
import com.exemplo.paivapack.core.SlayerSigns;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Lê as adagas de blaze do jogador: o modo de cada uma e em que tecla ela está. Só observa os cliques, nunca clica. */
public final class DaggerMode {
    /** @param key a tecla da barra, de 1 a 9 */
    record Found(String name, String mode, int key) { }

    private static final Pattern TITLE = Pattern.compile("\\W*(ASHEN|AURIC|SPIRIT|CRYSTAL)\\W*");
    private static final Daggers all = new Daggers();

    private DaggerMode() { }

    static void register() {
        UseItemCallback.EVENT.register((player, level, hand) -> used(player, hand));
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> used(player, hand));
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> used(player, hand));
    }

    private static InteractionResult used(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !SkyBlock.active() || player != Minecraft.getInstance().player) return InteractionResult.PASS;
        String stored = stored(player.getMainHandItem());
        if (stored != null) all.clicked(stored, System.currentTimeMillis());
        return InteractionResult.PASS;
    }

    public static void titled(Component text) {
        if (!SkyBlock.active()) return;
        Matcher m = TITLE.matcher(Texts.plain(text).strip());
        if (m.matches()) all.titled(m.group(1));
    }

    private static String stored(ItemStack item) {
        if (item.isEmpty()) return null;
        return SlayerSigns.dagger(SkyBlockItem.id(item), SkyBlockItem.attuned(item), SkyBlockItem.lore(item));
    }

    /** O modo da adaga na mão, ou nulo sem uma. */
    static String held() {
        String stored = stored(Minecraft.getInstance().player.getMainHandItem());
        return stored == null ? null : all.mode(stored, System.currentTimeMillis());
    }

    /** A adaga da barra que dá esta sintonia, ou nulo se ela não está lá. */
    static Found bar(String mode) {
        var inventory = Minecraft.getInstance().player.getInventory();
        for (int i = 0; i < 9; i++) {
            String stored = stored(inventory.getItem(i));
            if (stored == null || SlayerSigns.needsFire(stored) != SlayerSigns.needsFire(mode)) continue;
            return new Found(SlayerSigns.name(SkyBlockItem.id(inventory.getItem(i))), all.mode(stored, System.currentTimeMillis()), i + 1);
        }
        return null;
    }
}
