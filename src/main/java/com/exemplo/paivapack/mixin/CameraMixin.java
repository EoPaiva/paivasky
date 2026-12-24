package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.PaivaPack;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No F5, a parede atrás do jogador não empurra a câmera para cima dele. */
@Mixin(Camera.class)
abstract class CameraMixin {

    @Inject(method = "getMaxZoom", at = @At("HEAD"), cancellable = true)
    private void paivapack$free(float wanted, CallbackInfoReturnable<Float> cir) {
        if (PaivaPack.config().freeCamera) cir.setReturnValue(wanted);
    }
}
