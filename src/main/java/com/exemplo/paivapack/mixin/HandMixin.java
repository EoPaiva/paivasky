package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.world.SkyBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Item menor na mão, na visão do próprio jogador. */
@Mixin(ItemInHandRenderer.class)
abstract class HandMixin {

    @Inject(method = "renderItem", at = @At("HEAD"))
    private void paivapack$smaller(LivingEntity holder, ItemStack item, ItemDisplayContext context, PoseStack pose,
                                   SubmitNodeCollector out, int light, CallbackInfo ci) {
        // Quem chama já guardou a posição antes, então a mudança acaba junto com o item
        if (context.firstPerson() && PaivaPack.config().smallHand && SkyBlock.active()) pose.scale(0.62F, 0.62F, 0.62F);
    }
}
