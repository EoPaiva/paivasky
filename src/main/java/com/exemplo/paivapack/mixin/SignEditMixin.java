package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.hud.SignSum;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.font.TextFieldHelper;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Mostra o resultado de uma conta escrita na placa. Tab troca a conta pelo resultado, à vista do jogador. */
@Mixin(AbstractSignEditScreen.class)
abstract class SignEditMixin {
    @Shadow @Final private String[] messages;
    @Shadow private int line;
    @Shadow private TextFieldHelper signField;

    @Shadow private void setMessage(String text) { }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void paivapack$sum(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta, CallbackInfo info) { SignSum.draw(g, messages[line]); }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void paivapack$fill(KeyEvent event, CallbackInfoReturnable<Boolean> info) {
        String sum = event.key() == GLFW.GLFW_KEY_TAB ? SignSum.result(messages[line]) : null;
        if (sum == null) return;
        setMessage(sum);
        signField.setCursorToEnd();
        info.setReturnValue(true);
    }
}
