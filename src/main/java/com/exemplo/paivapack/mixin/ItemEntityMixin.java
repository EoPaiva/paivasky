package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.PaivaPack;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Itens no chão maiores, para achar o drop. O nome em cima deles é desenhado depois e fica do tamanho normal. */
@Mixin(ItemEntityRenderer.class)
abstract class ItemEntityMixin {
    @Unique
    private static final float BIG = 1.8F;

    // Só enfeite: se outro mod trocar este desenho, a opção para de valer em vez de derrubar o jogo
    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", require = 0,
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER))
    private void paivapack$big(ItemEntityRenderState state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera, CallbackInfo ci) {
        if (PaivaPack.config().bigItems) pose.scale(BIG, BIG, BIG);
    }
}
