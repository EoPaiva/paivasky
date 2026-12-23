package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.world.BlockChanges;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Só lê os blocos que o servidor trocou. */
@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {

    @Inject(method = "setServerVerifiedBlockState", at = @At("TAIL"))
    private void paivapack$changed(BlockPos pos, BlockState state, int flags, CallbackInfo ci) { BlockChanges.changed(pos, state); }
}
