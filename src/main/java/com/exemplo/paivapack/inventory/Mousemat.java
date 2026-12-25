package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.SkyBlock;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/** Na barra de itens, o Squeaky Mousemat fica marcado quando o jogador já está olhando para a direção guardada nele. */
public final class Mousemat {
    private static final float NEAR = 0.2F;
    private static final Map<ItemStack, float[]> mats = new IdentityHashMap<>();

    private Mousemat() { }

    public static void register() {
        SkyBlock.onRead(() -> {
            mats.clear();
            if (!PaivaPack.config().mousemat) return;
            var bag = Minecraft.getInstance().player.getInventory();
            for (int i = 0; i < 9; i++) {
                ItemStack item = bag.getItem(i);
                if (item.isEmpty() || !SkyBlockItem.id(item).equals("SQUEAKY_MOUSEMAT")) continue;
                Float yaw = null;
                Float pitch = null;
                for (String line : SkyBlockItem.lore(item)) {
                    String text = line.strip();
                    if (text.matches("Selected Yaw: -?[\\d.]+")) yaw = (float) Digits.real(text.substring(14));
                    if (text.matches("Selected Pitch: -?[\\d.]+")) pitch = (float) Digits.real(text.substring(16));
                }
                if (yaw != null && pitch != null) mats.put(item, new float[] {yaw, pitch});
            }
        });
        SkyBlock.onLeave(mats::clear);
    }

    public static void draw(GuiGraphicsExtractor g, ItemStack item, int x, int y) {
        if (mats.isEmpty()) return;
        float[] want = mats.get(item);
        if (want == null) return;
        var me = Minecraft.getInstance().player;
        double off = Math.max(Math.abs(Math.IEEEremainder(me.getYRot() - want[0], 360)), Math.abs(me.getXRot() - want[1]));
        g.fill(x, y + 15, x + 16, y + 16, Colors.argb(1, com.exemplo.paivapack.paint.Ink.see(off < NEAR ? Colors.READY : off < 5 ? 0xFFD58A : Colors.DANGER)));
    }
}
