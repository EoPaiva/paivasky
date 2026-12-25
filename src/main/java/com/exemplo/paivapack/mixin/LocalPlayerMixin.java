package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.inventory.Protect;
import com.exemplo.paivapack.inventory.SlotLocks;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Um item protegido, ou em um espaço trancado, não cai com a tecla de largar. */
@Mixin(LocalPlayer.class)
abstract class LocalPlayerMixin {

    @Inject(method = "drop", at = @At("HEAD"), cancellable = true)
    private void paivapack$keep(boolean all, CallbackInfoReturnable<Boolean> cir) {
        if (Protect.keepsHeld() || SlotLocks.keepsHeld()) cir.setReturnValue(false);
    }
}
