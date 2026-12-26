package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.inventory.Untouched;
import com.exemplo.paivapack.inventory.ItemCooldowns;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Vale para a hotbar e para qualquer inventário. */
@Mixin(GuiGraphicsExtractor.class)
abstract class GuiGraphicsMixin {

    @Inject(method = "itemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at = @At("TAIL"))
    private void paivapack$cooldown(Font font, ItemStack item, int x, int y, String text, CallbackInfo ci) {
        if (!Untouched.open()) ItemCooldowns.draw((GuiGraphicsExtractor) (Object) this, font, item, x, y);
    }
}
