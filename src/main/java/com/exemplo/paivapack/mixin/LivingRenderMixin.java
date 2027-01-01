package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.inventory.ItemLooks;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.StarredMobs;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tira o vermelho dos mobs feridos e troca o rosto da cabeça que a pessoa veste. */
@Mixin(LivingEntityRenderer.class)
abstract class LivingRenderMixin {

    @WrapOperation(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;"))
    private Object paivapack$head(ItemStack item, DataComponentType<?> type, Operation<Object> get) { return ItemLooks.head(item, (ResolvableProfile) get.call(item, type)); }

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL"))
    private void paivapack$noHurt(LivingEntity entity, LivingEntityRenderState state, float delta, CallbackInfo ci) {
        Config c = PaivaPack.config();
        if (c.noHurt && entity.deathTime == 0 && SkyBlock.active()) state.hasRedOverlay = false;
        if (StarredMobs.reveals(entity)) state.isInvisible = state.isInvisibleToPlayer = false;
    }
}
