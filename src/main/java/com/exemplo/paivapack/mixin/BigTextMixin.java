package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.world.GameText;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Os títulos do meio da tela em português, só no desenho: os campos continuam com o texto do servidor, que outros mods leem. */
@Mixin(Hud.class)
abstract class BigTextMixin {
    @Shadow
    private Component title;
    @Shadow
    private Component subtitle;

    @ModifyExpressionValue(method = "extractTitle", at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/Hud;title:Lnet/minecraft/network/chat/Component;"))
    private Component paivapack$title(Component text) { return GameText.big(text); }

    @ModifyExpressionValue(method = "extractTitle", at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/Hud;subtitle:Lnet/minecraft/network/chat/Component;"))
    private Component paivapack$subtitle(Component text) { return GameText.big(text); }

    /** O português é mais comprido: o texto encolhe até caber na tela. A primeira escala é a do título; a segunda, a da linha embaixo dele. */
    @WrapOperation(method = "extractTitle", at = @At(value = "INVOKE", target = "Lorg/joml/Matrix3x2fStack;scale(FF)Lorg/joml/Matrix3x2f;", ordinal = 0))
    private Matrix3x2f paivapack$fitTitle(Matrix3x2fStack pose, float x, float y, Operation<Matrix3x2f> original, @Local(argsOnly = true) GuiGraphicsExtractor g) {
        float fit = GameText.fit(title, x, g.guiWidth());
        return original.call(pose, x * fit, y * fit);
    }

    @WrapOperation(method = "extractTitle", at = @At(value = "INVOKE", target = "Lorg/joml/Matrix3x2fStack;scale(FF)Lorg/joml/Matrix3x2f;", ordinal = 1))
    private Matrix3x2f paivapack$fitSubtitle(Matrix3x2fStack pose, float x, float y, Operation<Matrix3x2f> original, @Local(argsOnly = true) GuiGraphicsExtractor g) {
        float fit = GameText.fit(subtitle, x, g.guiWidth());
        return original.call(pose, x * fit, y * fit);
    }

    @ModifyExpressionValue(method = "extractOverlayMessage", at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/Hud;overlayMessageString:Lnet/minecraft/network/chat/Component;"))
    private Component paivapack$bar(Component text) { return GameText.big(text); }
}
