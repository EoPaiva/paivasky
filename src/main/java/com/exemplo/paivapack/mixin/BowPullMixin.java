package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.hud.HandView;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.IsUsingItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** O arco curto do jogador não mostra a corda puxada: ele atira na hora. */
@Mixin(IsUsingItem.class)
abstract class BowPullMixin {

    @ModifyReturnValue(method = "get", at = @At("RETURN"))
    private boolean paivapack$rests(boolean using, ItemStack item, ClientLevel level, LivingEntity holder, int seed, ItemDisplayContext context) {
        return using && !(holder == Minecraft.getInstance().player && HandView.rests(item));
    }
}
