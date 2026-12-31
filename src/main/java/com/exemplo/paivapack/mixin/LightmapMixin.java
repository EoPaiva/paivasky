package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.world.SafariView;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tudo claro: a luz mínima de qualquer bloco vira branca. */
@Mixin(LightmapRenderStateExtractor.class)
abstract class LightmapMixin {
    @Shadow
    private boolean needsUpdate;
    @Unique
    private boolean paivapack$was;

    /** O jogo, e o BadOptimizations mais ainda, só refaz a luz quando algo do mundo muda; ligar a opção também conta. */
    @Inject(method = "extract", at = @At("HEAD"))
    private void paivapack$again(LightmapRenderState state, float partial, CallbackInfo ci) {
        boolean now = PaivaPack.config().fullBright;
        if (now != paivapack$was) needsUpdate = true;
        paivapack$was = now;
    }

    @Inject(method = "extract", at = @At("TAIL"))
    private void paivapack$bright(LightmapRenderState state, float partial, CallbackInfo ci) {
        if (SafariView.lights()) state.darknessEffectScale = 0;
        if (!PaivaPack.config().fullBright) return;
        state.ambientColor = LightmapRenderStateExtractor.WHITE;
        state.darknessEffectScale = 0;
        state.bossOverlayWorldDarkening = 0;
    }
}
