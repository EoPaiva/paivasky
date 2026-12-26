package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.Keys;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Cofl;
import com.exemplo.paivapack.mixin.ContainerScreenAccessor;
import com.exemplo.paivapack.ui.ItemScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;

/** Uma tecla em cima de um item abre o preço e a receita dele. Fechar volta para o mesmo baú. */
public final class ItemKey {
    private ItemKey() { }

    public static void register(KeyMapping.Category category) {
        KeyMapping key = Keys.add("item", InputConstants.KEY_H, category);
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?>) || Untouched.is(screen)) return;
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> {
                if (!PaivaPack.config().coflHistory || !key.matches(event) || screen.getFocused() instanceof EditBox) return true;
                Slot slot = ((ContainerScreenAccessor) screen).paivapack$hovered();
                String price = slot == null ? null : SkyBlockItem.priceKey(slot.getItem());
                if (!Cofl.known(price)) return true;
                mc.gui.setScreen(new ItemScreen(screen, price, slot.getItem()));
                return false;
            });
        });
    }
}
