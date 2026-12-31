package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.MarkStyle;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.Rarity;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.world.SkyBlock;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/** Pinta o fundo do item com a cor da raridade. */
public final class RarityBack {
    /** O jogo cria outro objeto quando o item muda, então cada descrição é lida uma vez. */
    private static final Map<ItemStack, Integer> known = new WeakHashMap<>();

    private RarityBack() { }

    public static void draw(GuiGraphicsExtractor g, ItemStack item, int x, int y) {
        if (item.isEmpty() || !(PaivaPack.config().rarity || PaivaPack.config().rarityLetters) || !SkyBlock.active()) return;
        int raw = color(item);
        if (raw < 0) return;
        int color = Ink.see(raw);
        if (PaivaPack.config().rarityLetters) letter(g, raw, color, x, y);
        if (!PaivaPack.config().rarity) return;
        MarkStyle look = PaivaPack.config().mark(Kind.RARITY_SLOT);
        g.fillGradient(x, y, x + 16, y + 16, Colors.argb(0.286 * look.fill, color), Colors.argb(look.fill, color));
        g.fill(x, y + 16 - Math.clamp(Math.round((float) look.width), 1, 4), x + 16, y + 16, Colors.argb(look.line, color));
    }

    /** A inicial da raridade no canto, em inglês como o jogo escreve: a cor deixa de ser a única pista. */
    private static void letter(GuiGraphicsExtractor g, int raw, int color, int x, int y) {
        String text = Rarity.letter(raw);
        g.pose().pushMatrix();
        g.pose().translate(x + 0.5F, y + 0.5F);
        g.pose().scale(0.6F, 0.6F);
        g.text(Minecraft.getInstance().font, text, 0, 0, Colors.argb(1, Colors.soft(color)), true);
        g.pose().popMatrix();
    }

    public static int color(ItemStack item) { return known.computeIfAbsent(item, i -> Rarity.color(SkyBlockItem.lore(i))); }
}
