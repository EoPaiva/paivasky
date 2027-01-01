package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.inventory.ItemLooks;
import com.exemplo.paivapack.inventory.Untouched;
import com.exemplo.paivapack.PaivaPack;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** O brilho de encantamento desenha cada item duas vezes. */
@Mixin(ItemStack.class)
abstract class GlintMixin {

    @Inject(method = "hasFoil", at = @At("HEAD"), cancellable = true)
    private void paivapack$noGlint(CallbackInfoReturnable<Boolean> cir) {
        Boolean chosen = ItemLooks.glint((ItemStack) (Object) this); // o que a pessoa escolheu para este item vale mais
        if (chosen != null) cir.setReturnValue(chosen);
        else if (PaivaPack.config().noGlint && !Untouched.open()) cir.setReturnValue(false);
    }
}
