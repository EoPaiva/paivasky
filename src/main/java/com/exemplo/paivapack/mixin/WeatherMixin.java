package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.PaivaPack;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WeatherEffectRenderer.class)
abstract class WeatherMixin {

    @Inject(method = {"extractRenderState", "render"}, at = @At("HEAD"), cancellable = true, require = 2)
    private void paivapack$noRain(CallbackInfo ci) {
        if (PaivaPack.config().noWeather) ci.cancel();
    }
}
