package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.performance.Startup;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Com tudo carregado, a tela da Mojang ainda leva dois segundos sumindo, e os cliques não passam. O jogo mesmo a fecha, só que na hora. */
@Mixin(LoadingOverlay.class)
abstract class LoadingOverlayMixin {
    private static final long paivapack$WHOLE = 2000;

    @Shadow private long fadeOutStart;

    @Inject(method = "tick", at = @At("TAIL"), require = 0)
    private void paivapack$done(CallbackInfo ci) {
        if (fadeOutStart > 0 && Startup.fast()) fadeOutStart = Math.min(fadeOutStart, Util.getMillis() - paivapack$WHOLE);
    }
}
