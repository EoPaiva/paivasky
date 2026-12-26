package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.ui.Opening;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.realmsclient.gui.screens.RealmsNotificationsScreen;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.components.SplashRenderer;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * O menu principal continua sendo o do jogo, com os mesmos botões; só o desenho deles muda. Nada é cancelado: o que outro mod desenha antes,
 * no meio ou depois continua aparecendo. Um mod que troque alguma destas peças ganha dela, e por isso nenhuma é obrigatória.
 */
@Mixin(TitleScreen.class)
abstract class TitleScreenMixin {
    private static final String paivapack$WIDGETS = "Lnet/minecraft/client/gui/screens/Screen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V";

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void paivapack$begin(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta, CallbackInfo ci) { Opening.begin((TitleScreen) (Object) this); }

    @Inject(method = "extractRenderState", require = 0, at = @At(value = "INVOKE", target = paivapack$WIDGETS))
    private void paivapack$before(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta, CallbackInfo ci) { Opening.hide(); }

    @Inject(method = "extractRenderState", require = 0, at = @At(value = "INVOKE", target = paivapack$WIDGETS, shift = At.Shift.AFTER))
    private void paivapack$after(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta, CallbackInfo ci) { Opening.title(g, mouseX, mouseY); }

    @WrapWithCondition(method = "extractRenderState", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/LogoRenderer;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IF)V"))
    private boolean paivapack$logo(LogoRenderer logo, GuiGraphicsExtractor g, int width, float alpha) { return !Opening.showing(); }

    @WrapWithCondition(method = "extractRenderState", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/SplashRenderer;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;ILnet/minecraft/client/gui/Font;F)V"))
    private boolean paivapack$splash(SplashRenderer splash, GuiGraphicsExtractor g, int width, Font font, float alpha) { return !Opening.showing(); }

    @WrapWithCondition(method = "extractRenderState", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)V"))
    private boolean paivapack$version(GuiGraphicsExtractor g, Font font, String text, int x, int y, int color) { return !Opening.showing(); }

    @WrapWithCondition(method = "extractRenderState", require = 0, at = @At(value = "INVOKE", target = "Lcom/mojang/realmsclient/gui/screens/RealmsNotificationsScreen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"))
    private boolean paivapack$realms(RealmsNotificationsScreen realms, GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) { return !Opening.showing(); }
}
