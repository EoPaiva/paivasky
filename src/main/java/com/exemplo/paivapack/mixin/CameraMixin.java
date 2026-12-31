package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.CameraDistance;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.world.ZoomKey;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Camera;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No F5, a parede atrás do jogador não empurra a câmera para cima dele, e a distância e o campo de visão são os escolhidos. */
@Mixin(value = Camera.class, priority = 900) // antes do OdinClient (1000): a troca dele fica por fora da nossa e vence sempre
abstract class CameraMixin {
    @Inject(method = "getMaxZoom", at = @At("HEAD"), cancellable = true)
    private void paivapack$free(float wanted, CallbackInfoReturnable<Float> cir) {
        if (Edition.FULL && PaivaPack.config().freeCamera) cir.setReturnValue(wanted);
    }

    /** Trocada no mesmo lugar em que o OdinClient troca a dele: com os dois ligados, vale uma distância só. */
    @WrapOperation(method = "alignWithEntity", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
    private double paivapack$far(LivingEntity who, Holder<Attribute> what, Operation<Double> original) {
        double given = original.call(who, what);
        if (!Edition.FULL || !PaivaPack.config().cameraLook) return given;
        return CameraDistance.of(given, who.getAttributeValue(what), PaivaPack.config().cameraDistance);
    }

    @ModifyExpressionValue(method = "calculateFov", at = @At(value = "INVOKE", target = "Ljava/lang/Integer;intValue()I"))
    private int paivapack$wide(int degrees) {
        return Edition.FULL && PaivaPack.config().cameraLook && PaivaPack.config().cameraFov > 0 ? PaivaPack.config().cameraFov : degrees;
    }

    /** O zoom é o último a mexer: vale por cima da corrida, da água e do campo de visão escolhido. */
    @ModifyReturnValue(method = "calculateFov", at = @At("RETURN"))
    private float paivapack$zoom(float degrees) { return ZoomKey.angle(degrees); }
}
