package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.ui.GameButtons;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fundos, divisórias, abas, caixas e barras de rolagem das telas do jogo são imagens: as do mod entram no lugar só dessas, e só nessas telas. */
@Mixin(GuiGraphicsExtractor.class)
abstract class GamePiecesMixin {
    @Inject(method = "blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void paivapack$sprite(RenderPipeline how, Identifier image, int x, int y, int w, int h, int color, CallbackInfo ci) {
        if (GameButtons.piece((GuiGraphicsExtractor) (Object) this, image, x, y, w, h)) ci.cancel();
    }

    @Inject(method = "blit(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIIIII)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void paivapack$image(RenderPipeline how, Identifier image, int x, int y, float u, float v, int w, int h, int partW, int partH, int allW, int allH, int color, CallbackInfo ci) {
        if (GameButtons.piece((GuiGraphicsExtractor) (Object) this, image, x, y, w, h)) ci.cancel();
    }
}
