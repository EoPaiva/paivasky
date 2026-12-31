package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.world.SafariView;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.WaterFogEnvironment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Com a água clara do Safari, a névoa de dentro dela vai para longe. */
@Mixin(WaterFogEnvironment.class)
abstract class WaterFogMixin {

    @Inject(method = "setupFog", at = @At("RETURN"))
    private void paivapack$clear(FogData fog, Camera camera, ClientLevel level, float distance, DeltaTracker delta, CallbackInfo ci) {
        if (!SafariView.clear()) return;
        float far = Math.max(4096, distance * 2);
        fog.environmentalStart = far;
        fog.environmentalEnd = fog.skyEnd = fog.cloudEnd = far + 1024;
    }
}
