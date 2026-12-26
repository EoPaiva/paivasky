package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.inventory.Untouched;
import com.exemplo.paivapack.inventory.ChestLook;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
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

    /** O vidro preto que só enche o menu não aparece. Ele continua lá, e o clique nele também. */
    @WrapWithCondition(method = "extractSlots", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;extractSlot(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/inventory/Slot;II)V"))
    private boolean paivapack$filler(AbstractContainerScreen<?> self, GuiGraphicsExtractor g, Slot slot, int mouseX, int mouseY) { return !ChestLook.filler(self, slot); }

    @ModifyExpressionValue(method = {"extractSlotHighlightBack", "extractSlotHighlightFront"}, require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/Slot;isHighlightable()Z"))
    private boolean paivapack$lit(boolean lit) { return lit && !ChestLook.filler((AbstractContainerScreen<?>) (Object) this, ((ContainerScreenAccessor) this).paivapack$hovered()); }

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
