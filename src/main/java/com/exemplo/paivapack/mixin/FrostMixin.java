package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.world.SafariView;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** O gelo nas bordas da tela não aparece no bioma Icy. É só o desenho: o jogador continua congelando. */
@Mixin(Hud.class)
abstract class FrostMixin {

    @ModifyExpressionValue(method = "extractCameraOverlays", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getTicksFrozen()I"))
    private int paivapack$frost(int ticks) { return SafariView.thaws() ? 0 : ticks; }
}
