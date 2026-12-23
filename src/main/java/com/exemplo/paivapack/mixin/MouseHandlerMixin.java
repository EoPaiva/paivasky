package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.world.SkyBlock;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** O servidor fecha um menu e abre o próximo logo depois. O mouse fica onde estava em vez de voltar ao meio. */
@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
    @Unique private static final long PAIVAPACK$NEXT = 1000;
    @Shadow private double xpos;
    @Shadow private double ypos;
    @Shadow private boolean mouseGrabbed;
    @Unique private double paivapack$x;
    @Unique private double paivapack$y;
    @Unique private long paivapack$at;

    @Inject(method = "grabMouse", at = @At("HEAD"))
    private void paivapack$leave(CallbackInfo ci) {
        if (mouseGrabbed) return;
        paivapack$x = xpos;
        paivapack$y = ypos;
        paivapack$at = System.currentTimeMillis();
    }

    @Inject(method = "releaseMouse", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/platform/InputConstants;grabOrReleaseMouse(Lcom/mojang/blaze3d/platform/Window;IDD)V"))
    private void paivapack$back(CallbackInfo ci) {
        if (!PaivaPack.config().keepCursor || !SkyBlock.active() || System.currentTimeMillis() - paivapack$at > PAIVAPACK$NEXT) return;
        xpos = paivapack$x;
        ypos = paivapack$y;
    }
}
