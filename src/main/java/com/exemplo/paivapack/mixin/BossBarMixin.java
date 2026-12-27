package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.world.BossBars;
import com.exemplo.paivapack.world.GameText;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Collection;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A vida do boss em número, ao lado do nome, e a barra de quem já morreu fora da tela. */
@Mixin(BossHealthOverlay.class)
abstract class BossBarMixin {

    @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/LerpingBossEvent;getName()Lnet/minecraft/network/chat/Component;"))
    private Component paivapack$health(Component name, @Local LerpingBossEvent bar) { return BossBars.name(name, GameText.board(name), bar.getProgress()); }

    @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "INVOKE", target = "Ljava/util/Map;values()Ljava/util/Collection;"))
    private Collection<LerpingBossEvent> paivapack$alive(Collection<LerpingBossEvent> all) { return BossBars.alive(all); }
}
