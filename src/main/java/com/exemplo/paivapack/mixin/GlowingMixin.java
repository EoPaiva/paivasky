package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.world.Glow;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** O Sodium tem o seu próprio corte de mobs tapados, antes do jogo, e só deixa passar quem o jogo diz que brilha. */
@Mixin(Minecraft.class)
abstract class GlowingMixin {
    @ModifyReturnValue(method = "shouldEntityAppearGlowing", at = @At("RETURN"))
    private boolean paivapack$glow(boolean glowing, Entity entity) { return glowing || Glow.of(entity) != null; }
}
