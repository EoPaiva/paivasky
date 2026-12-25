package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.world.Glass;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** O mesmo vidro com o Sodium, que monta o mundo do jeito dele. Se o Sodium mudar, só o vidro some. */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.world.LevelSlice", remap = false)
abstract class SodiumSliceMixin {

    @ModifyReturnValue(method = "getBlockState(III)Lnet/minecraft/world/level/block/state/BlockState;", at = @At("RETURN"), require = 0)
    private BlockState paivapack$glass(BlockState state, int x, int y, int z) { return Glass.of(x, y, z, state); }
}
