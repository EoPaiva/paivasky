package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.inventory.ItemLooks;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A cor que a pessoa escolheu, no corpo e no inventário: os dois desenhos perguntam aqui. */
@Mixin(DyedItemColor.class)
abstract class DyedColorMixin {
    @ModifyReturnValue(method = "getOrDefault", at = @At("RETURN"))
    private static int paivapack$color(int sent, @Local(argsOnly = true) ItemStack item) { return ItemLooks.color(item, sent); }
}
