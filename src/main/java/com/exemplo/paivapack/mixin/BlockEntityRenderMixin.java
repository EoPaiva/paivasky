package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.performance.Performance;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockEntityRenderDispatcher.class)
abstract class BlockEntityRenderMixin {

    @Inject(method = "tryExtractRenderState", at = @At("HEAD"), cancellable = true)
    private void paivapack$hide(BlockEntity block, float delta, ModelFeatureRenderer.CrumblingOverlay breaking,
                                boolean offScreen, CallbackInfoReturnable<BlockEntityRenderState> cir) {
        if (Performance.hides(block)) cir.setReturnValue(null);
    }
}
