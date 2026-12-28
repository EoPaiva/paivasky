package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.hud.ScreenExtras;
import com.exemplo.paivapack.world.DaggerMode;
import com.exemplo.paivapack.world.DamageText;
import com.exemplo.paivapack.world.DungeonRoute;
import com.exemplo.paivapack.world.OwnSounds;
import com.exemplo.paivapack.world.Particles;
import com.exemplo.paivapack.world.Puzzles;
import com.exemplo.paivapack.world.Sounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lê o que chegou, depois de o jogo tratar. Nada é mudado nem segurado, fora o som que o jogador trocou por um dele. */
@Mixin(ClientPacketListener.class)
abstract class PacketMixin {
    @Unique
    private Vec3 paivapack$before;

    /** Entra depois da passagem para a linha do jogo: antes dela o jogador ainda não pode ser lido. */
    @Inject(method = "handleMovePlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V", shift = At.Shift.AFTER))
    private void paivapack$beforeMove(ClientboundPlayerPositionPacket packet, CallbackInfo ci) {
        var player = Minecraft.getInstance().player;
        paivapack$before = player == null ? null : player.position();
    }

    @Inject(method = "handleMovePlayer", at = @At("TAIL"))
    private void paivapack$moved(ClientboundPlayerPositionPacket packet, CallbackInfo ci) { if (paivapack$before != null) Puzzles.moved(paivapack$before); }

    @Inject(method = "handleSetEntityData", at = @At("TAIL"))
    private void paivapack$named(ClientboundSetEntityDataPacket packet, CallbackInfo ci) {
        Entity entity = Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(packet.id());
        if (entity != null) DamageText.named(entity);
    }

    /** Antes de o jogo tirar o item do chão: depois ele não existe mais. */
    @Inject(method = "handleTakeItemEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V", shift = At.Shift.AFTER))
    private void paivapack$picked(ClientboundTakeItemEntityPacket packet, CallbackInfo ci) {
        if (Minecraft.getInstance().level != null && Minecraft.getInstance().level.getEntity(packet.getItemId()) instanceof ItemEntity item) DungeonRoute.picked(item);
    }

    @Inject(method = "handleSetTime", at = @At("TAIL"))
    private void paivapack$time(ClientboundSetTimePacket packet, CallbackInfo ci) { ScreenExtras.time(packet.gameTime()); }

    @Inject(method = "handleSoundEvent", at = @At("TAIL"))
    private void paivapack$sound(ClientboundSoundPacket packet, CallbackInfo ci) { Sounds.heard(packet); }

    /** O som que o jogador trocou não toca. Só o som: o que o servidor fez não muda. */
    @Inject(method = "handleSoundEvent", cancellable = true, at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V", shift = At.Shift.AFTER))
    private void paivapack$ownSound(ClientboundSoundPacket packet, CallbackInfo ci) {
        if (!OwnSounds.replaces(packet)) return;
        Sounds.heard(packet);
        ci.cancel();
    }

    /** O jogo escreve no meio da tela em qual sintonia a adaga ficou. */
    @Inject(method = "setTitleText", at = @At("TAIL"))
    private void paivapack$title(ClientboundSetTitleTextPacket packet, CallbackInfo ci) { DaggerMode.titled(packet.text()); }

    @Inject(method = "setSubtitleText", at = @At("TAIL"))
    private void paivapack$subtitle(ClientboundSetSubtitleTextPacket packet, CallbackInfo ci) { DaggerMode.titled(packet.text()); }

    @Inject(method = "handleParticleEvent", at = @At("TAIL"))
    private void paivapack$particle(ClientboundLevelParticlesPacket packet, CallbackInfo ci) { Particles.seen(packet); }
}
