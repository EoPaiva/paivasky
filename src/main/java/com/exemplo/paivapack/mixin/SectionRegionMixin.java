package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.world.Glass;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Portas e pilares de vidro, no desenho do jogo sem o Sodium. Não há evento para trocar só o desenho de um bloco. */
@Mixin(RenderSectionRegion.class)
abstract class SectionRegionMixin {

    @ModifyReturnValue(method = "getBlockState", at = @At("RETURN"))
    private BlockState paivapack$glass(BlockState state, BlockPos pos) { return Glass.of(pos.getX(), pos.getY(), pos.getZ(), state); }
}
