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

/** A mesma troca de distância, com o outro mod aplicado antes do PaivaSky: a ordem entre dois mods não é garantida. */
@Mixin(value = Camera.class, priority = 500)
abstract class OdinCameraFirstMixin {
    @WrapOperation(method = "alignWithEntity", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
    private double odin$distanceFirst(LivingEntity who, Holder<Attribute> what, Operation<Double> original) { return FakeOdin.first > 0 ? FakeOdin.first : original.call(who, what); }
}
