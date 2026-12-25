package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.core.HandLook;
import com.exemplo.paivapack.hud.HandView;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Quanto dura o golpe do próprio jogador, só no desenho. O pacote do golpe sai no mesmo momento de sempre. */
@Mixin(LivingEntity.class)
abstract class SwingSpeedMixin {
    @Shadow public InteractionHand swingingArm;

    @ModifyReturnValue(method = "getCurrentSwingDuration", at = @At("RETURN"))
    private int paivapack$ticks(int now) {
        HandLook h = HandView.look();
        if (h == null || (Object) this != Minecraft.getInstance().player) return now;
        InteractionHand hand = swingingArm == null ? InteractionHand.MAIN_HAND : swingingArm;
        return h.ticks(now, ((LivingEntity) (Object) this).getItemInHand(hand).getSwingAnimation().duration());
    }
}
