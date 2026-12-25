package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.performance.Background;
import com.exemplo.paivapack.performance.MonoChannel;
import com.exemplo.paivapack.world.OwnSounds;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Camera;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SoundEngine.class)
abstract class SoundEngineMixin {
    @Shadow @Final private ChannelAccess channelAccess;
    @Unique private boolean paivapack$mono;

    @ModifyReturnValue(method = "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F", at = @At("RETURN"))
    private float paivapack$background(float volume, @Local(argsOnly = true) SoundInstance sound) { return OwnSounds.volume(sound, Background.volume(sound, volume)); }

    /** Um som que começa agora usa outra conta. */
    @ModifyExpressionValue(method = "play", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/sounds/SoundEngine;calculateVolume(FLnet/minecraft/sounds/SoundSource;)F"))
    private float paivapack$start(float volume, @Local(argsOnly = true) SoundInstance sound) { return OwnSounds.volume(sound, Background.volume(sound, volume)); }

    /** O jogador andou: a distância até cada som mudou. Uma vez mais depois de desligar, para cada um voltar ao lugar. */
    @Inject(method = "updateSource", at = @At("TAIL"))
    private void paivapack$center(Camera camera, CallbackInfo ci) {
        boolean on = MonoChannel.on();
        if (on || paivapack$mono) channelAccess.executeOnChannels(all -> all.forEach(c -> ((MonoChannel) c).paivapack$center()));
        paivapack$mono = on;
    }
}
