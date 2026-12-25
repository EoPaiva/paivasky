package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.world.ZoomKey;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No F5, a parede atrás do jogador não empurra a câmera para cima dele, e a distância e o campo de visão são os escolhidos. */
@Mixin(Camera.class)
abstract class CameraMixin {
    /** Quantos blocos o jogo usa. */
    @Unique private static final double NORMAL = 4;

    @Inject(method = "getMaxZoom", at = @At("HEAD"), cancellable = true)
    private void paivapack$free(float wanted, CallbackInfoReturnable<Float> cir) {
        if (Edition.FULL && PaivaPack.config().freeCamera) cir.setReturnValue(wanted);
    }

    @ModifyArg(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"))
    private float paivapack$far(float wanted) {
        if (!Edition.FULL || !PaivaPack.config().cameraLook) return wanted;
        return (float) (wanted * PaivaPack.config().cameraDistance / NORMAL);
    }

    @ModifyExpressionValue(method = "calculateFov", at = @At(value = "INVOKE", target = "Ljava/lang/Integer;intValue()I"))
    private int paivapack$wide(int degrees) {
        return Edition.FULL && PaivaPack.config().cameraLook && PaivaPack.config().cameraFov > 0 ? PaivaPack.config().cameraFov : degrees;
    }

    /** O zoom é o último a mexer: vale por cima da corrida, da água e do campo de visão escolhido. */
    @ModifyReturnValue(method = "calculateFov", at = @At("RETURN"))
    private float paivapack$zoom(float degrees) { return ZoomKey.angle(degrees); }
}
