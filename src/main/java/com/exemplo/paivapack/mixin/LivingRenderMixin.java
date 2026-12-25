package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.StarredMobs;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tira o vermelho dos mobs feridos. */
@Mixin(LivingEntityRenderer.class)
abstract class LivingRenderMixin {

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL"))
    private void paivapack$noHurt(LivingEntity entity, LivingEntityRenderState state, float delta, CallbackInfo ci) {
        Config c = PaivaPack.config();
        if (c.noHurt && entity.deathTime == 0 && SkyBlock.active()) state.hasRedOverlay = false;
        if (StarredMobs.reveals(entity)) state.isInvisible = state.isInvisibleToPlayer = false;
    }
}
