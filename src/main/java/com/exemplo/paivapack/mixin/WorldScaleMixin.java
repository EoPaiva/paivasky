package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.performance.WorldScale;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Matrix4fc;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** O mundo em uma tela menor. Todo o jogo pergunta a tela ao mesmo método, então basta trocar a resposta enquanto o mundo é desenhado. */
@Mixin(GameRenderer.class)
abstract class WorldScaleMixin {
    @Shadow @Final private RenderTarget mainRenderTarget;

    @WrapOperation(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;render("
            + "Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lnet/minecraft/client/DeltaTracker;Z"
            + "Lnet/minecraft/client/renderer/state/level/CameraRenderState;Lorg/joml/Matrix4fc;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;Z)V"))
    private void paivapack$smaller(LevelRenderer renderer, GraphicsResourceAllocator pool, DeltaTracker delta, boolean outline, CameraRenderState camera,
                                   Matrix4fc view, GpuBufferSlice fog, Vector4f color, boolean sky, Operation<Void> draw) {
        WorldScale.draw(mainRenderTarget, () -> draw.call(renderer, pool, delta, outline, camera, view, fog, color, sky));
    }

    @ModifyReturnValue(method = "mainRenderTarget", at = @At("RETURN"))
    private RenderTarget paivapack$target(RenderTarget real) { return WorldScale.target(real); }
}
