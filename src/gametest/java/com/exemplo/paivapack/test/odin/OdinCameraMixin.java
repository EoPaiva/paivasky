package com.exemplo.paivapack.test.odin;

import com.exemplo.paivapack.test.FakeOdin;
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

@Mixin(Camera.class)
abstract class OdinCameraMixin {
    @WrapOperation(method = "alignWithEntity", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
    private double odin$distance(LivingEntity who, Holder<Attribute> what, Operation<Double> original) { return FakeOdin.distance > 0 ? FakeOdin.distance : original.call(who, what); }

    @Inject(method = "getMaxZoom", at = @At("HEAD"), cancellable = true)
    private void odin$clip(float most, CallbackInfoReturnable<Float> cir) { if (FakeOdin.clip) cir.setReturnValue(most); }
}
