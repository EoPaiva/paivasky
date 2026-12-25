package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.world.Glow;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** O jogo não desenha quem está em um pedaço do mapa tapado; quem brilha precisa ser desenhado para o brilho existir. */
@Mixin(LevelExtractor.class)
abstract class LevelExtractorMixin {
    @ModifyExpressionValue(method = "isEntityVisible", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;isSectionCompiledAndVisible(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean paivapack$glow(boolean seen, @Local(argsOnly = true) Entity entity) { return seen || Glow.of(entity) != null; }
}
