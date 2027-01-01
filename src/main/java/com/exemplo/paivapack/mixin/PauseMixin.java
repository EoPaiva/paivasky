package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.ui.GameButtons;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.PauseScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A janela atrás dos botões do Esc. */
@Mixin(PauseScreen.class)
abstract class PauseMixin {
    @Shadow @Final private boolean showPauseMenu;

    @Inject(method = "extractBackground", at = @At("TAIL"), require = 0)
    private void paivapack$window(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (showPauseMenu) GameButtons.window(g, (PauseScreen) (Object) this);
    }
}
