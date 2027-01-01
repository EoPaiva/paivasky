package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.inventory.ItemLooks;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** O modelo e o enfeite que a pessoa escolheu para a armadura. O modelo é lido duas vezes no método, então muda o próprio parâmetro. */
@Mixin(EquipmentLayerRenderer.class)
abstract class EquipmentLayerMixin {
    private static final String LAYERS = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;"
            + "Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V";

    @ModifyVariable(method = LAYERS, at = @At("HEAD"), argsOnly = true)
    private ResourceKey<EquipmentAsset> paivapack$armor(ResourceKey<EquipmentAsset> sent, @Local(argsOnly = true) ItemStack item) { return ItemLooks.armor(item, sent); }

    @WrapOperation(method = LAYERS, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;"))
    private Object paivapack$trim(ItemStack item, DataComponentType<?> type, Operation<Object> get) { return ItemLooks.trim(item, (ArmorTrim) get.call(item, type)); }
}
