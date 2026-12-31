package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.world.SafariView;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.fog.environment.DarknessFogEnvironment;
import net.minecraft.client.renderer.fog.environment.MobEffectFogEnvironment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A névoa preta de cegueira e de escuridão não aparece. */
@Mixin(MobEffectFogEnvironment.class)
abstract class EffectFogMixin {

    @ModifyReturnValue(method = "isApplicable", at = @At("RETURN"))
    private boolean paivapack$see(boolean applies) { return applies && !PaivaPack.config().noBlindness && !(SafariView.lights() && (Object) this instanceof DarknessFogEnvironment); }
}
