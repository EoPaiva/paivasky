package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.inventory.Untouched;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.inventory.RarityBack;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
abstract class SlotMixin {

    @Inject(method = "extractSlot", at = @At("HEAD"))
    private void paivapack$rarity(GuiGraphicsExtractor g, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
        if (!Untouched.is((AbstractContainerScreen<?>) (Object) this)) RarityBack.draw(g, slot.getItem(), slot.x, slot.y);
    }

    /** Cabeças maiores: o desenho delas ocupa só metade do espaço. */
    @WrapOperation(method = "extractSlot", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;item(Lnet/minecraft/world/item/ItemStack;III)V"))
    private void paivapack$head(GuiGraphicsExtractor g, ItemStack item, int x, int y, int seed, Operation<Void> original) {
        if (!PaivaPack.config().bigHeads || !item.is(Items.PLAYER_HEAD) || Untouched.is((AbstractContainerScreen<?>) (Object) this)) {
            original.call(g, item, x, y, seed);
            return;
        }
        g.pose().pushMatrix();
        g.pose().translate(x + 8, y + 8);
        g.pose().scale(1.35F);
        original.call(g, item, -8, -8, seed);
        g.pose().popMatrix();
    }
}
