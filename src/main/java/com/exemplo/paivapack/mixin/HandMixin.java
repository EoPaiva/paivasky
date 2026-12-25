package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.core.HandLook;
import com.exemplo.paivapack.hud.HandView;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionfc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** O item na mão, na visão do próprio jogador: tamanho, lugar, giro e golpe. O Fabric não tem evento para esse desenho. */
@Mixin(ItemInHandRenderer.class)
abstract class HandMixin {

    @Inject(method = "renderItem", at = @At("HEAD"))
    private void paivapack$shape(LivingEntity holder, ItemStack item, ItemDisplayContext context, PoseStack pose,
                                 SubmitNodeCollector out, int light, CallbackInfo ci) {
        // Quem chama já guardou a posição antes, então a mudança acaba junto com o item
        HandView.shape(pose, context);
    }

    @Inject(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", ordinal = 0, shift = At.Shift.AFTER))
    private void paivapack$place(AbstractClientPlayer player, float partial, float turn, InteractionHand hand, float attack, ItemStack item, float lowered,
                                 PoseStack pose, SubmitNodeCollector out, int light, CallbackInfo ci) {
        HandView.place(pose, hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite());
    }

    @ModifyVariable(method = "submitArmWithItem", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private float paivapack$swing(float attack, @Local(argsOnly = true) ItemStack item) { return HandView.swing(attack, item); }

    @ModifyVariable(method = "submitArmWithItem", at = @At("HEAD"), argsOnly = true, ordinal = 3)
    private float paivapack$raised(float lowered) {
        HandLook h = HandView.look();
        return h != null && h.instant ? 0 : lowered;
    }

    @ModifyReturnValue(method = "shouldInstantlyReplaceVisibleItem", at = @At("RETURN"))
    private boolean paivapack$atOnce(boolean now) {
        HandLook h = HandView.look();
        return now || h != null && h.instant;
    }

    @WrapWithCondition(method = "submitHandsWithItems", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;mulPose(Lorg/joml/Quaternionfc;)V"))
    private boolean paivapack$still(PoseStack pose, Quaternionfc sway) {
        HandLook h = HandView.look();
        return h == null || !h.still;
    }

    @ModifyArg(method = "swingArm", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"), index = 0)
    private float paivapack$arcX(float x) { return x * HandView.arc(); }

    @ModifyArg(method = "swingArm", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"), index = 1)
    private float paivapack$arcY(float y) { return y * HandView.arc(); }

    @ModifyArg(method = "swingArm", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"), index = 2)
    private float paivapack$arcZ(float z) { return z * HandView.arc(); }

    /** Os quatro giros se anulam com a mão parada, em qualquer tamanho. */
    @ModifyArg(method = "applyItemArmAttackTransform", at = @At(value = "INVOKE", target = "Lcom/mojang/math/Axis;rotationDegrees(F)Lorg/joml/Quaternionf;"))
    private float paivapack$arcTurn(float degrees) { return degrees * HandView.arc(); }

    @ModifyExpressionValue(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/AbstractClientPlayer;isUsingItem()Z"))
    private boolean paivapack$noPull(boolean using, @Local(argsOnly = true) ItemStack item) { return using && !HandView.rests(item); }
}
