package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Rarity;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.SkyBlock;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/** Pinta o fundo do item com a cor da raridade. */
public final class RarityBack {
    /** O jogo cria outro objeto quando o item muda, então cada descrição é lida uma vez. */
    private static final Map<ItemStack, Integer> known = new WeakHashMap<>();

    private RarityBack() { }

    public static void draw(GuiGraphicsExtractor g, ItemStack item, int x, int y) {
        if (item.isEmpty() || !PaivaPack.config().rarity || !SkyBlock.active()) return;
        int color = color(item);
        if (color < 0) return;
        g.fillGradient(x, y, x + 16, y + 16, Colors.argb(0.12F, color), Colors.argb(0.42F, color));
        g.fill(x, y + 15, x + 16, y + 16, Colors.argb(0.9F, color));
    }

    public static int color(ItemStack item) { return known.computeIfAbsent(item, i -> Rarity.color(SkyBlockItem.lore(i))); }
}
