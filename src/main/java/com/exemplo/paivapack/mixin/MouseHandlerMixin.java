package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.hud.ScreenExtras;
import com.exemplo.paivapack.world.MouseLock;
import com.exemplo.paivapack.world.ZoomKey;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.player.LocalPlayer;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** O servidor fecha um menu e abre o próximo logo depois. O mouse fica onde estava em vez de voltar ao meio. */
@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
    @Unique private static final long PAIVAPACK$NEXT = 5000;
    @Shadow private double xpos;
    @Shadow private double ypos;
    @Shadow private boolean mouseGrabbed;
    @Unique private double paivapack$x;
    @Unique private double paivapack$y;
    @Unique private long paivapack$at;

    /** Só conta: o clique segue igual. */
    @Inject(method = "onButton", at = @At("HEAD"))
    private void paivapack$count(long window, MouseButtonInfo button, int action, CallbackInfo ci) {
        if (mouseGrabbed && action == GLFW.GLFW_PRESS && PaivaPack.config().clicksPanel) ScreenExtras.clicked(button.button());
    }

    /** O jogo já gastou o movimento do mouse; aqui ele só não vira a câmera. */
    @Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
    private void paivapack$hold(CallbackInfo ci) { if (MouseLock.on()) ci.cancel(); }

    @WrapOperation(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void paivapack$slow(LocalPlayer player, double x, double y, Operation<Void> turn) { turn.call(player, ZoomKey.turn(x), ZoomKey.turn(y)); }

    /** Com o zoom na tela, a roda não troca o item da mão. */
    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void paivapack$wheel(long window, double x, double y, CallbackInfo ci) { if (ZoomKey.wheel(y)) ci.cancel(); }

    @Inject(method = "grabMouse", at = @At("HEAD"))
    private void paivapack$leave(CallbackInfo ci) {
        if (mouseGrabbed) return;
        paivapack$x = xpos;
        paivapack$y = ypos;
        paivapack$at = System.currentTimeMillis();
    }

    /** A posição vai também na chamada: é ela que move o cursor de verdade. */
    @WrapOperation(method = "releaseMouse", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/platform/InputConstants;grabOrReleaseMouse(Lcom/mojang/blaze3d/platform/Window;IDD)V"))
    private void paivapack$back(Window window, int mode, double x, double y, Operation<Void> move) {
        if (PaivaPack.config().keepCursor && System.currentTimeMillis() - paivapack$at <= PAIVAPACK$NEXT) {
            x = xpos = paivapack$x;
            y = ypos = paivapack$y;
        }
        move.call(window, mode, x, y);
    }
}
