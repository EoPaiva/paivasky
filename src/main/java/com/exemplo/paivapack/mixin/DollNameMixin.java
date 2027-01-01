package com.exemplo.paivapack.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** O boneco do inventário continua sem nome, mesmo com o próprio nick ligado na terceira pessoa. */
@Mixin(InventoryScreen.class)
abstract class DollNameMixin {

    @ModifyReturnValue(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;", at = @At("RETURN"))
    private static EntityRenderState paivapack$noName(EntityRenderState state, @Local(argsOnly = true) LivingEntity entity) {
        if (entity == Minecraft.getInstance().player) {
            state.nameTag = null;
            state.scoreText = null;
        }
        return state;
    }
}
