package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.performance.Performance;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Os pedaços de bloco quebrado. Cancelar aqui evita até criá-los. */
@Mixin(ClientLevel.class)
abstract class BlockDebrisMixin {

    @Inject(method = {"addDestroyBlockEffect", "addBreakingBlockEffect"}, at = @At("HEAD"), cancellable = true, require = 2)
    private void paivapack$noDebris(CallbackInfo ci) {
        if (Performance.hides(ParticleTypes.BLOCK)) ci.cancel();
    }
}
