package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.world.SafariView;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tira o fogo que cobre a tela quando o jogador está queimando, e o azul de quando ele está embaixo da água. */
@Mixin(ScreenEffectRenderer.class)
abstract class FireMixin {

    @Inject(method = "submitFire", at = @At("HEAD"), cancellable = true)
    private static void paivapack$noFire(PoseStack pose, SubmitNodeCollector out, TextureAtlasSprite sprite, CallbackInfo ci) {
        if (PaivaPack.config().noFire) ci.cancel();
    }

    @Inject(method = "submitWater", at = @At("HEAD"), cancellable = true)
    private static void paivapack$noWater(Minecraft mc, PoseStack pose, SubmitNodeCollector out, CallbackInfo ci) {
        if (PaivaPack.config().noWater || SafariView.clear()) ci.cancel();
    }
}
