package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.ui.Letters;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Larguras e quebras de linha das telas do jogo, na letra em que elas vão ser escritas. */
@Mixin(Font.class)
abstract class FontMixin {
    /** A conta da largura de uma letra, escrita dentro do construtor da fonte. */
    private static final String paivapack$WIDTH = "lambda$new$0";

    @ModifyExpressionValue(method = paivapack$WIDTH, require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Style;getFont()Lnet/minecraft/network/chat/FontDescription;"))
    private FontDescription paivapack$measure(FontDescription asked, @Local(argsOnly = true) Style style) { return Letters.measure(asked, style); }

    @ModifyExpressionValue(method = paivapack$WIDTH, require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Style;isBold()Z"))
    private boolean paivapack$wide(boolean bold, @Local(argsOnly = true) Style style) { return Letters.widens(bold, style); }
}
