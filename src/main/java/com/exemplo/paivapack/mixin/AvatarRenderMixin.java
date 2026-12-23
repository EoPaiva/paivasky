package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.world.SkyBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Mostra a skin do próprio jogador sem a armadura por cima. */
@Mixin(AvatarRenderer.class)
abstract class AvatarRenderMixin {

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
            at = @At("TAIL"))
    private void paivapack$noArmor(Avatar entity, AvatarRenderState state, float delta, CallbackInfo ci) {
        if (!PaivaPack.config().hideArmor || entity != Minecraft.getInstance().player || !SkyBlock.active()) return;
        state.headEquipment = ItemStack.EMPTY;
        state.chestEquipment = ItemStack.EMPTY;
        state.legsEquipment = ItemStack.EMPTY;
        state.feetEquipment = ItemStack.EMPTY;
        // Capacetes que são cabeças ou blocos ficam guardados à parte
        state.wornHeadType = null;
        state.wornHeadProfile = null;
        state.headItem.clear();
    }
}
