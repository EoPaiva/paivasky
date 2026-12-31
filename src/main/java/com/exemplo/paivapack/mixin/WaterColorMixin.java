package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.world.SafariView;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A água do Safari menos opaca, no desenho do jogo sem o Sodium. Não há evento para a cor de um líquido por lugar. */
@Mixin(FluidRenderer.class)
abstract class WaterColorMixin {

    @ModifyExpressionValue(method = "tesselate", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/color/block/BlockTintSource;colorInWorld(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/client/renderer/block/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;)I"))
    private int paivapack$water(int color, @Local(argsOnly = true) FluidState fluid, @Local(argsOnly = true) BlockPos at) {
        return fluid.is(FluidTags.WATER) ? SafariView.water(color, at) : color;
    }
}
