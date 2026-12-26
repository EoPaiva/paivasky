package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.ui.GameButtons;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractStringWidget;
import net.minecraft.client.gui.components.StringWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Os títulos das telas do jogo, de uma linha só, com a letra do mod. */
@Mixin(AbstractStringWidget.class)
abstract class TitleTextMixin {
    @WrapWithCondition(method = "extractWidgetRenderState", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/AbstractStringWidget;visitLines(Lnet/minecraft/client/gui/ActiveTextCollector;)V"))
    private boolean paivapack$title(AbstractStringWidget self, ActiveTextCollector out, @Local(argsOnly = true) GuiGraphicsExtractor g) { return self.getClass() != StringWidget.class || !GameButtons.words(g, self); }
}
