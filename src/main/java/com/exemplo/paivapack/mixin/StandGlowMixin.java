package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.world.Forest;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** No Safari, o suporte de armadura é invisível e só carrega a cabeça da criatura: o contorno fica nela, e não no suporte. */
@Mixin(ArmorStandRenderer.class)
abstract class StandGlowMixin {
    @ModifyReturnValue(method = "getRenderType(Lnet/minecraft/client/renderer/entity/state/ArmorStandRenderState;ZZZ)Lnet/minecraft/client/renderer/rendertype/RenderType;", at = @At("RETURN"))
    private RenderType paivapack$headOnly(RenderType type, @Local(argsOnly = true) ArmorStandRenderState state) { return type != null && state.isInvisible && state.outlineColor != 0 && Forest.safari() ? null : type; }
}
