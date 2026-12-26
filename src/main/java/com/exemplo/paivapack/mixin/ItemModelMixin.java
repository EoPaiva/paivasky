package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.inventory.Untouched;
import com.exemplo.paivapack.PaivaPack;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Desenha o item comum do Minecraft no lugar da textura do pacote do Hypixel. O pacote continua aceito, então o servidor não reclama. */
@Mixin(ItemModelResolver.class)
abstract class ItemModelMixin {
    @Unique private static final String PAIVAPACK$PACK = "hypixel_skyblock";

    @WrapOperation(method = "appendItemLayers", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;"))
    private Object paivapack$plain(ItemStack item, DataComponentType<?> type, Operation<Object> get) {
        Object model = get.call(item, type);
        return PaivaPack.config().noHypixelTextures && model instanceof Identifier id && id.getNamespace().equals(PAIVAPACK$PACK) && !Untouched.open() ? item.getPrototype().get(type) : model;
    }
}
