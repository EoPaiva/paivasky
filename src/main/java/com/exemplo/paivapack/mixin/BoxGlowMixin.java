package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.world.Forest;
import com.exemplo.paivapack.world.GlowBox;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.EntityTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** O Duplico é feito de blocos do mapa, e o que se clica é uma área vazia que o jogo não desenha: o contorno dela é feito aqui. */
@Mixin(EntityRenderer.class)
abstract class BoxGlowMixin {
    @Inject(method = "submit", at = @At("HEAD"))
    private void paivapack$box(EntityRenderState state, PoseStack poses, SubmitNodeCollector out, CameraRenderState camera, CallbackInfo ci) {
        if (state.outlineColor != 0 && state.entityType == EntityTypes.INTERACTION && Forest.safari()) GlowBox.submit(state, poses, out);
    }
}
