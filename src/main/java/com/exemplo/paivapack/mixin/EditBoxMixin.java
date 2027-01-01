package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.ui.GameButtons;
import com.exemplo.paivapack.ui.Letters;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EditBox.class)
abstract class EditBoxMixin {
    /** O clique e a rolagem do texto medem letras fora do desenho da tela. */
    @WrapMethod(method = "findClickedPositionInText", require = 0)
    private int paivapack$clicked(MouseButtonEvent event, Operation<Integer> original) {
        Letters.enter();
        try {
            return original.call(event);
        } finally {
            Letters.leave();
        }
    }

    @WrapMethod(method = "scrollTo", require = 0)
    private void paivapack$scroll(int to, Operation<Void> original) {
        Letters.enter();
        try {
            original.call(to);
        } finally {
            Letters.leave();
        }
    }

    @WrapMethod(method = "updateTextPosition", require = 0)
    private void paivapack$place(Operation<Void> original) {
        Letters.enter();
        try {
            original.call();
        } finally {
            Letters.leave();
        }
    }

    @WrapWithCondition(method = "extractWidgetRenderState", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    private boolean paivapack$border(GuiGraphicsExtractor g, RenderPipeline how, Identifier image, int x, int y, int w, int h) { return !GameButtons.field(g, (AbstractWidget) (Object) this); }
}
