package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Keys;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.ItemCompare;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.mixin.ContainerScreenAccessor;
import com.exemplo.paivapack.paint.Colors;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Com o mouse sobre um item: comparar com outro e rolar as descrições que não cabem na tela. */
public final class ItemHover {
    private static final float STEP = 18;
    private static final int MARGIN = 6;
    private static Map<String, ItemCompare.Change> pinned;
    private static String pinnedName = "";
    private static ItemStack pinnedItem = ItemStack.EMPTY;
    private static Slot scrolled;
    private static float offset;

    private ItemHover() { }

    public static void register(KeyMapping.Category category) {
        KeyMapping key = Keys.add("comparar", InputConstants.KEY_K, category);
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?>)) return;
            scrolled = null;
            offset = 0;
            ScreenMouseEvents.afterMouseScroll(screen).register((s, x, y, across, down, used) -> {
                Slot slot = ((ContainerScreenAccessor) screen).paivapack$hovered();
                if (!PaivaPack.config().tooltipScroll || slot == null || !slot.hasItem()) return used;
                if (slot != scrolled) offset = 0;
                scrolled = slot;
                offset += (float) down * STEP;
                return used;
            });
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> {
                if (!PaivaPack.config().itemCompare || !key.matches(event) || screen.getFocused() instanceof EditBox) return true;
                Slot slot = ((ContainerScreenAccessor) screen).paivapack$hovered();
                pin(slot == null ? ItemStack.EMPTY : slot.getItem());
                return false;
            });
        });
    }

    private static void pin(ItemStack item) {
        Tooltips.forget();
        if (item.isEmpty() || item == pinnedItem || !SkyBlockItem.isReal(item)) {
            pinned = null;
            pinnedItem = ItemStack.EMPTY;
            return;
        }
        pinned = ItemCompare.stats(SkyBlockItem.lore(item));
        pinnedItem = item;
        pinnedName = item.getHoverName().getString();
        Alerts.quiet(t("Comparando com ", "Comparing with ") + pinnedName);
    }

    /** Quanto a descrição desce agora. O jogo encosta as compridas embaixo, então só o que passou do alto da tela pode rolar. */
    public static float scroll(AbstractContainerScreen<?> screen, int tall) {
        if (!PaivaPack.config().tooltipScroll || scrolled == null || ((ContainerScreenAccessor) screen).paivapack$hovered() != scrolled) return 0;
        offset = Math.clamp(offset, 0, Math.max(0, tall + 2 * MARGIN - screen.height));
        return offset;
    }

    static List<Component> changes(ItemStack item) {
        if (pinned == null || item == pinnedItem || !PaivaPack.config().itemCompare) return List.of();
        List<ItemCompare.Change> all = ItemCompare.changes(pinned, ItemCompare.stats(SkyBlockItem.lore(item)));
        if (all.isEmpty()) return List.of();
        List<Component> rows = new ArrayList<>(List.of(Component.literal(t("Comparado com ", "Compared with ") + pinnedName).withColor(Colors.DIM)));
        for (ItemCompare.Change c : all) {
            String by = (c.by() < 0 ? "-" : "+") + SkyTime.number(Math.abs(c.by())) + (c.percent() ? "%" : "");
            rows.add(Component.literal(c.stat() + "  ").withColor(Colors.DIM).append(Component.literal(by).withColor(c.by() < 0 ? Colors.DANGER : Colors.READY)));
        }
        return rows;
    }
}
