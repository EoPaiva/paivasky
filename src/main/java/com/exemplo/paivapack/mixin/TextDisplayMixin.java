package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.world.Critters;
import net.minecraft.client.renderer.entity.state.TextDisplayEntityRenderState;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** O nome que o servidor escreve em cima de uma criatura do Safari sai quando o nosso está no lugar. Sem texto, o jogo não desenha nada. */
@Mixin(targets = "net.minecraft.client.renderer.entity.DisplayRenderer$TextDisplayRenderer")
abstract class TextDisplayMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Display$TextDisplay;Lnet/minecraft/client/renderer/entity/state/TextDisplayEntityRenderState;F)V", at = @At("TAIL"))
    private void paivapack$cover(Display.TextDisplay entity, TextDisplayEntityRenderState state, float part, CallbackInfo ci) {
        if (Critters.covers(entity)) state.textRenderState = null;
    }
}
