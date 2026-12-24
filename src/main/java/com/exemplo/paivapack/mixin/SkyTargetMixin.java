package com.exemplo.paivapack.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** O céu guarda a tela em que nasceu. Com o mundo em uma tela menor, ele precisa perguntar de novo, ou desenha em uma que já não existe. */
@Mixin(SkyRenderer.class)
abstract class SkyTargetMixin {

    @ModifyExpressionValue(method = {"renderSkyDisc", "renderDarkDisc", "renderSun", "renderMoon", "renderStars", "renderSunriseAndSunset", "renderEndSky", "renderEndFlash"},
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/SkyRenderer;renderTarget:Lcom/mojang/blaze3d/pipeline/RenderTarget;"))
    private RenderTarget paivapack$current(RenderTarget kept) { return Minecraft.getInstance().gameRenderer.mainRenderTarget(); }
}
