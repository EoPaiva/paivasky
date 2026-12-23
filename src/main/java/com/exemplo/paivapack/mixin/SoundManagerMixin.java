package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.world.MobSounds;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Não toca os sons que o jogador pediu para calar. */
@Mixin(SoundManager.class)
abstract class SoundManagerMixin {

    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void paivapack$mute(SoundInstance sound, CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
        if (MobSounds.mutes(sound.getIdentifier().getPath())) cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
    }
}
