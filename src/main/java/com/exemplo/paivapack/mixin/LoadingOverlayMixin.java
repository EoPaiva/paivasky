package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.performance.Startup;
import com.exemplo.paivapack.ui.Opening;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Com tudo carregado, a tela da Mojang ainda leva dois segundos sumindo, e os cliques não passam. O jogo mesmo a fecha, só que na hora.
 * Com a abertura do mod, a cor, a logo e a barra são as dele; o que carrega e quando termina continua com o jogo.
 */
@Mixin(LoadingOverlay.class)
abstract class LoadingOverlayMixin {
    private static final long paivapack$WHOLE = 2000;
    private static final String paivapack$LOGO = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIIIII)V";

    @Shadow private long fadeOutStart;
    @Shadow private float currentProgress;

    @Inject(method = "tick", at = @At("TAIL"), require = 0)
    private void paivapack$done(CallbackInfo ci) {
        if (fadeOutStart > 0 && Startup.fast()) fadeOutStart = Math.min(fadeOutStart, Util.getMillis() - paivapack$WHOLE);
    }

    @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "INVOKE", target = "Ljava/util/function/IntSupplier;getAsInt()I"), require = 0)
    private int paivapack$color(int color) { return Opening.loading() ? 0xFF150C29 : color; }

    /** A primeira metade da logo dá lugar ao desenho inteiro do mod. */
    @WrapWithCondition(method = "extractRenderState", at = @At(value = "INVOKE", target = paivapack$LOGO, ordinal = 0), require = 0)
    private boolean paivapack$logo(GuiGraphicsExtractor g, RenderPipeline how, Identifier image, int x, int y, float u, float v, int w, int h, int partW, int partH, int allW, int allH, int color) {
        if (!Opening.loading()) return true;
        Opening.load(g, currentProgress, ARGB.alpha(color) / 255F);
        return false;
    }

    @WrapWithCondition(method = "extractRenderState", at = @At(value = "INVOKE", target = paivapack$LOGO, ordinal = 1), require = 0)
    private boolean paivapack$otherHalf(GuiGraphicsExtractor g, RenderPipeline how, Identifier image, int x, int y, float u, float v, int w, int h, int partW, int partH, int allW, int allH, int color) { return !Opening.loading(); }

    @WrapWithCondition(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/LoadingOverlay;extractProgressBar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIIF)V"), require = 0)
    private boolean paivapack$bar(LoadingOverlay self, GuiGraphicsExtractor g, int left, int top, int right, int bottom, float alpha) { return !Opening.loading(); }
}
