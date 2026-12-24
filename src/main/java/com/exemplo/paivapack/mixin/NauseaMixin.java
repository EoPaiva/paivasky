package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.PaivaPack;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A náusea não gira a tela. Só o desenho pergunta esta força; o efeito em si continua. */
@Mixin(LivingEntity.class)
abstract class NauseaMixin {

    @ModifyReturnValue(method = "getEffectBlendFactor", at = @At("RETURN"))
    private float paivapack$steady(float strength, Holder<MobEffect> effect, float partial) {
        return effect == MobEffects.NAUSEA && PaivaPack.config().noNausea ? 0 : strength;
    }
}
