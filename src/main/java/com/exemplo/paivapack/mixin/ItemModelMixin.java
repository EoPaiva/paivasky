package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.inventory.PlainLook;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Desenha o item comum do Minecraft no lugar da textura do pacote do Hypixel. O pacote continua aceito e carregado, então o servidor não reclama. */
@Mixin(ItemModelResolver.class)
abstract class ItemModelMixin {
    @WrapOperation(method = "appendItemLayers", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;"))
    private Object paivapack$plain(ItemStack item, DataComponentType<?> type, Operation<Object> get) {
        return get.call(item, type) instanceof Identifier id ? PlainLook.model(item, id) : null;
    }
}
