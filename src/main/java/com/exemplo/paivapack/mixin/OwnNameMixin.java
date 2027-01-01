package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.PaivaPack;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.scores.Team;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** O jogo esconde o nome só de quem é dono da câmera. Na terceira pessoa, com a opção ligada, o jogador deixa de ser exceção. Não há evento da Fabric API para isso. */
@Mixin(LivingEntityRenderer.class)
abstract class OwnNameMixin {

    @ModifyExpressionValue(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;D)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getCameraEntity()Lnet/minecraft/world/entity/Entity;"))
    private Entity paivapack$ownName(Entity camera, @Local(argsOnly = true) LivingEntity entity) {
        Minecraft mc = Minecraft.getInstance();
        if (entity != mc.player || !PaivaPack.config().ownName || mc.options.getCameraType().isFirstPerson()) return camera;
        // Quando o servidor esconde o nome, os outros também não veem
        Team team = entity.getTeam();
        return team != null && team.getNameTagVisibility() == Team.Visibility.NEVER ? camera : null;
    }
}
