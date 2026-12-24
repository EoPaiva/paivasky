package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.PaivaPack;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Água, lava, fogo e portais param no primeiro desenho. */
@Mixin(TextureAtlas.class)
abstract class TextureAtlasMixin {

    @Inject(method = "cycleAnimationFrames", at = @At("HEAD"), cancellable = true)
    private void paivapack$still(CallbackInfo ci) {
        if (PaivaPack.config().stillTextures) ci.cancel();
    }
}
