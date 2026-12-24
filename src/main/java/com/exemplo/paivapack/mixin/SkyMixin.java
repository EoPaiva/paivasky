package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.PaivaPack;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sem sol, lua e estrelas: o fundo fica na cor da neblina. */
@Mixin(LevelRenderer.class)
abstract class SkyMixin {

    @Inject(method = "addSkyPass", at = @At("HEAD"), cancellable = true)
    private void paivapack$noSky(CallbackInfo ci) {
        if (PaivaPack.config().noSky) ci.cancel();
    }
}
