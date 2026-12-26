package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.ui.Opening;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Panorama;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Fora de um mundo, o fundo de toda tela do jogo é a paisagem girando. Com o menu do mod ele é preto, com a ilha apagada, e custa menos. */
@Mixin(Screen.class)
abstract class ScreenBackMixin {
    @WrapWithCondition(method = "extractPanorama", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/Panorama;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;II)V"))
    private boolean paivapack$back(Panorama panorama, GuiGraphicsExtractor g, int width, int height) { return !Opening.back((Screen) (Object) this, g, width, height); }
}
