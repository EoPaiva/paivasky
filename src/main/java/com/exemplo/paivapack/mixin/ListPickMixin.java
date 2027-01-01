package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.ui.GameButtons;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** O mundo, o servidor ou o pacote escolhido na lista: dois retângulos, o de fora e o de dentro. */
@Mixin(AbstractSelectionList.class)
abstract class ListPickMixin {
    private static final String paivapack$FILL = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V";

    @WrapWithCondition(method = "extractSelection", require = 0, at = @At(value = "INVOKE", target = paivapack$FILL, ordinal = 0))
    private boolean paivapack$outside(GuiGraphicsExtractor g, int left, int top, int right, int bottom, int color) { return !GameButtons.chosen(g, left, top, right, bottom); }

    @WrapWithCondition(method = "extractSelection", require = 0, at = @At(value = "INVOKE", target = paivapack$FILL, ordinal = 1))
    private boolean paivapack$inside(GuiGraphicsExtractor g, int left, int top, int right, int bottom, int color) { return !GameButtons.on(); }
}
