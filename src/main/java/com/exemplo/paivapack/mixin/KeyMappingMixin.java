package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.KeyCommands;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** O jogo passa por aqui em cada aperto de tecla ou botão do mouse, só quando não há tela aberta. */
@Mixin(KeyMapping.class)
abstract class KeyMappingMixin {

    @Inject(method = "click", at = @At("HEAD"), cancellable = true)
    private static void paivapack$press(InputConstants.Key key, CallbackInfo ci) {
        if (KeyCommands.press(key)) ci.cancel();
    }

    @Inject(method = "set", at = @At("HEAD"), cancellable = true)
    private static void paivapack$hold(InputConstants.Key key, boolean down, CallbackInfo ci) {
        if (!down) KeyCommands.release(key);
        else if (KeyCommands.owns(key)) ci.cancel();
    }
}
