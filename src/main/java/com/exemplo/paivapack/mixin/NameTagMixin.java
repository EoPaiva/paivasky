package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.world.Critters;
import com.exemplo.paivapack.performance.Performance;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** O que cada mob, jogador ou suporte leva para o desenho: sem fogo e sem nome de longe. */
@Mixin(EntityRenderer.class)
abstract class NameTagMixin {

    @Inject(method = "finalizeRenderState", at = @At("HEAD"))
    private void paivapack$lighter(Entity entity, EntityRenderState state, CallbackInfo ci) {
        if (PaivaPack.config().noMobFire) state.displayFireAnimation = false;
        if (state.nameTag != null && Critters.covers(entity)) state.nameTag = state.scoreText = null;
        if (state.nameTag == null || !Performance.hidesName(state.distanceToCameraSq)) return;
        state.nameTag = null;
        state.scoreText = null;
    }
}
