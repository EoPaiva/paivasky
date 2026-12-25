package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.world.ServerClock;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Só conta: o jogo já respondeu ao servidor quando isto roda. */
@Mixin(ClientCommonPacketListenerImpl.class)
abstract class PingMixin {

    @Inject(method = "handlePing", at = @At("TAIL"))
    private void paivapack$ping(ClientboundPingPacket packet, CallbackInfo ci) { ServerClock.ping(packet.getId()); }
}
