package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.ui.GameButtons;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** O controle deslizante: em vez do puxador de pedra, o quanto ele está cheio. */
@Mixin(AbstractSliderButton.class)
abstract class SliderMixin {
    private static final String paivapack$BLIT = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V";

    @Shadow protected double value;

    @WrapWithCondition(method = "extractWidgetRenderState", require = 0, at = @At(value = "INVOKE", target = paivapack$BLIT, ordinal = 0))
    private boolean paivapack$bar(GuiGraphicsExtractor g, RenderPipeline how, Identifier image, int x, int y, int w, int h, int color) { return !GameButtons.shape(g, (AbstractWidget) (Object) this, value); }

    @WrapWithCondition(method = "extractWidgetRenderState", require = 0, at = @At(value = "INVOKE", target = paivapack$BLIT, ordinal = 1))
    private boolean paivapack$handle(GuiGraphicsExtractor g, RenderPipeline how, Identifier image, int x, int y, int w, int h, int color) { return !GameButtons.on(); }

    @WrapWithCondition(method = "extractWidgetRenderState", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/AbstractSliderButton;extractScrollingStringOverContents(Lnet/minecraft/client/gui/ActiveTextCollector;Lnet/minecraft/network/chat/Component;I)V"))
    private boolean paivapack$label(AbstractSliderButton self, ActiveTextCollector out, Component message, int margin) { return !GameButtons.label(self, message); }
}
