package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.ui.Letters;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;

/** Qual link foi clicado em um texto: a conta é feita fora do desenho da tela, e precisa da mesma letra. */
@Mixin(ActiveTextCollector.ClickableStyleFinder.class)
abstract class TextClickMixin {
    @WrapMethod(method = "accept", require = 0)
    private void paivapack$find(TextAlignment side, int x, int y, ActiveTextCollector.Parameters how, FormattedCharSequence text, Operation<Void> original) {
        Letters.enter();
        try {
            original.call(side, x, y, how, text);
        } finally {
            Letters.leave();
        }
    }
}
