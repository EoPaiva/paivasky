package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.world.SafariView;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** A mesma água com o Sodium, que desenha os líquidos do jeito dele. Se o Sodium mudar, ela só volta a ser a do jogo. */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.DefaultFluidRenderer", remap = false)
abstract class SodiumWaterMixin {

    @ModifyExpressionValue(method = "updateQuad", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/api/util/ColorARGB;toABGR(I)I"), require = 0)
    private int paivapack$water(int color, @Local(argsOnly = true) FluidState fluid, @Local(argsOnly = true) BlockPos at) {
        return fluid.is(FluidTags.WATER) ? SafariView.water(color, at) : color;
    }
}
