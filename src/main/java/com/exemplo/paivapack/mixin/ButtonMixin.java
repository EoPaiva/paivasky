package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.ui.GameButtons;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A pedra e a letra do botão comum. Quem desenha o próprio botão, no jogo ou em outro mod, não passa por aqui. */
@Mixin(AbstractButton.class)
abstract class ButtonMixin {
    @WrapWithCondition(method = "extractDefaultSprite", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V"))
    private boolean paivapack$stone(GuiGraphicsExtractor g, RenderPipeline how, Identifier image, int x, int y, int w, int h, int color) { return !GameButtons.shape(g, (AbstractWidget) (Object) this, 0); }

    @WrapWithCondition(method = "extractDefaultLabel", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/AbstractButton;extractScrollingStringOverContents(Lnet/minecraft/client/gui/ActiveTextCollector;Lnet/minecraft/network/chat/Component;I)V"))
    private boolean paivapack$label(AbstractButton self, ActiveTextCollector out, Component message, int margin) { return !GameButtons.label(self, message); }
}
