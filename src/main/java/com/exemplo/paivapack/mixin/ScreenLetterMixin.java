package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.ui.Letters;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;

/** Diz quando se está dentro de uma tela: montar e desenhar. O que o jogo escreve fora dela, como o painel e os nomes no mundo, não muda. */
@Mixin(Screen.class)
abstract class ScreenLetterMixin {
    @WrapMethod(method = "extractRenderStateWithTooltipAndSubtitles", require = 0)
    private void paivapack$draw(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta, Operation<Void> original) {
        Letters.enter();
        try {
            original.call(g, mouseX, mouseY, delta);
        } finally {
            Letters.leave();
        }
    }

    @WrapMethod(method = "init(II)V", require = 0)
    private void paivapack$build(int width, int height, Operation<Void> original) {
        Letters.enter();
        try {
            original.call(width, height);
        } finally {
            Letters.leave();
        }
    }

    @WrapMethod(method = "resize", require = 0)
    private void paivapack$resize(int width, int height, Operation<Void> original) {
        Letters.enter();
        try {
            original.call(width, height);
        } finally {
            Letters.leave();
        }
    }

    @WrapMethod(method = "rebuildWidgets", require = 0)
    private void paivapack$rebuild(Operation<Void> original) {
        Letters.enter();
        try {
            original.call();
        } finally {
            Letters.leave();
        }
    }
}
