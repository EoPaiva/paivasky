package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.inventory.ItemLooks;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.resources.model.EquipmentAssetManager;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A capa some com asas e se afasta do peitoral: ela pergunta pelo modelo à parte do desenho da armadura, e a API do Fabric não tem evento para isso. */
@Mixin(CapeLayer.class)
abstract class CapeMixin {
    @WrapOperation(method = "hasLayer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/resources/model/EquipmentAssetManager;get(Lnet/minecraft/resources/ResourceKey;)Lnet/minecraft/client/resources/model/EquipmentClientInfo;"))
    private EquipmentClientInfo paivapack$chosen(EquipmentAssetManager all, ResourceKey<EquipmentAsset> sent, Operation<EquipmentClientInfo> get, @Local(argsOnly = true) ItemStack item) {
        return get.call(all, ItemLooks.armor(item, sent));
    }
}
