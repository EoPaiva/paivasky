package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.performance.Performance;
import com.exemplo.paivapack.world.SkyBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Mostra a skin do próprio jogador sem a armadura por cima, e os outros jogadores de perto quase transparentes. */
@Mixin(AvatarRenderer.class)
abstract class AvatarRenderMixin {

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
            at = @At("TAIL"))
    private void paivapack$noArmor(Avatar entity, AvatarRenderState state, float delta, CallbackInfo ci) {
        if (Performance.plain(entity)) {
            state.showCape = state.showHat = state.showJacket = state.showLeftPants = state.showRightPants = state.showLeftSleeve = state.showRightSleeve = false;
            state.parrotOnLeftShoulder = state.parrotOnRightShoulder = null;
            state.arrowCount = state.stingerCount = 0;
            paivapack$undress(state);
            return;
        }
        if (Performance.fades(entity)) {
            // Do jeito que o jogo mostra um companheiro invisível: dá para ver que ele está ali, e o que está atrás também
            state.isInvisible = true;
            state.isInvisibleToPlayer = false;
            state.showCape = false;
            state.rightHandItemState.clear();
            state.leftHandItemState.clear();
            paivapack$undress(state);
            return;
        }
        if (!PaivaPack.config().hideArmor || entity != Minecraft.getInstance().player || !SkyBlock.active()) return;
        paivapack$undress(state);
    }

    @Unique
    private static void paivapack$undress(AvatarRenderState state) {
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
