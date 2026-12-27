package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.inventory.InventoryExtras;
import com.exemplo.paivapack.inventory.ItemList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Os efeitos ficam no mesmo lugar da lista de itens e dos botões criados; quando eles aparecem, os efeitos dão a vez. */
@Mixin(EffectsInInventory.class)
abstract class EffectsMixin {

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void paivapack$list(GuiGraphicsExtractor g, int mouseX, int mouseY, CallbackInfo ci) {
        if (ItemList.showing() || InventoryExtras.widthRight(Minecraft.getInstance().gui.screen()) > 0) ci.cancel();
    }
}
