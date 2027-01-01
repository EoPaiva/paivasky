package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Hypixel;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** O mesmo que deixar "Pacotes de recursos do servidor: ativado" na lista: o jogo baixa e responde como sempre, só não pergunta. Quem desativou os pacotes do servidor continua vendo a pergunta. */
@Mixin(ClientCommonPacketListenerImpl.class)
abstract class PackPromptMixin {
    @Shadow @Final protected ServerData serverData;

    @ModifyExpressionValue(method = "handleResourcePackPush", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ServerData;getResourcePackStatus()Lnet/minecraft/client/multiplayer/ServerData$ServerPackStatus;"))
    private ServerData.ServerPackStatus paivapack$accept(ServerData.ServerPackStatus chosen, @Local(argsOnly = true) ClientboundResourcePackPushPacket packet) {
        if (chosen != ServerData.ServerPackStatus.PROMPT || !PaivaPack.config().packAccept || !packet.required() || !Hypixel.isAddress(serverData.ip)) return chosen;
        // O botão "Continuar" da tela faz isto antes de pedir o pacote; sem isto ele entra na fila e nunca é baixado
        Minecraft.getInstance().getDownloadedPackSource().allowServerPacks();
        return ServerData.ServerPackStatus.ENABLED;
    }
}
