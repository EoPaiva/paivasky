package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.ui.GameButtons;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EditBox.class)
abstract class EditBoxMixin {
    @WrapWithCondition(method = "extractWidgetRenderState", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    private boolean paivapack$border(GuiGraphicsExtractor g, RenderPipeline how, Identifier image, int x, int y, int w, int h) { return !GameButtons.field(g, (AbstractWidget) (Object) this); }
}
