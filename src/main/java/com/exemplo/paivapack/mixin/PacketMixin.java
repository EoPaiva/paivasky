package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.hud.ScreenExtras;
import com.exemplo.paivapack.world.DamageText;
import com.exemplo.paivapack.world.Particles;
import com.exemplo.paivapack.world.Sounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Só lê o que chegou, depois de o jogo tratar: nada é mudado nem segurado. */
@Mixin(ClientPacketListener.class)
abstract class PacketMixin {

    @Inject(method = "handleSetEntityData", at = @At("TAIL"))
    private void paivapack$named(ClientboundSetEntityDataPacket packet, CallbackInfo ci) {
        Entity entity = Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(packet.id());
        if (entity != null) DamageText.named(entity);
    }

    @Inject(method = "handleSetTime", at = @At("TAIL"))
    private void paivapack$time(ClientboundSetTimePacket packet, CallbackInfo ci) { ScreenExtras.time(packet.gameTime()); }

    @Inject(method = "handleSoundEvent", at = @At("TAIL"))
    private void paivapack$sound(ClientboundSoundPacket packet, CallbackInfo ci) { Sounds.heard(packet); }

    @Inject(method = "handleParticleEvent", at = @At("TAIL"))
    private void paivapack$particle(ClientboundLevelParticlesPacket packet, CallbackInfo ci) { Particles.seen(packet); }
}
