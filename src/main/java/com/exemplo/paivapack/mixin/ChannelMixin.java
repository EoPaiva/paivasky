package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.performance.MonoChannel;
import com.mojang.blaze3d.audio.Channel;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.openal.AL10;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** O som do mundo no meio dos dois ouvidos. Tudo aqui roda na linha de som do jogo, como os métodos que ele estende. */
@Mixin(Channel.class)
abstract class ChannelMixin implements MonoChannel {
    @Shadow @Final private int source;
    @Unique private Vec3 paivapack$at;
    /** Um som da tela, que já não tem lado. */
    @Unique private boolean paivapack$screen;
    @Unique private boolean paivapack$centered;

    @Inject(method = "setSelfPosition", at = @At("TAIL"))
    private void paivapack$placed(Vec3 at, CallbackInfo ci) {
        paivapack$at = at;
        paivapack$center();
    }

    @Inject(method = "setRelative", at = @At("TAIL"))
    private void paivapack$relative(boolean relative, CallbackInfo ci) {
        paivapack$screen = relative;
        // O jogo diz primeiro onde e só depois se é da tela: um som da tela volta para o lugar dele
        if (relative && paivapack$centered) AL10.alSourcefv(source, AL10.AL_POSITION, new float[] {(float) paivapack$at.x, (float) paivapack$at.y, (float) paivapack$at.z});
        paivapack$centered = false;
        paivapack$center();
    }

    @Override
    public void paivapack$center() {
        if (paivapack$screen || paivapack$at == null) return;
        if (MonoChannel.on()) {
            AL10.alSourcei(source, AL10.AL_SOURCE_RELATIVE, AL10.AL_TRUE);
            AL10.alSourcefv(source, AL10.AL_POSITION, MonoChannel.ahead(paivapack$at));
            paivapack$centered = true;
        } else if (paivapack$centered) {
            AL10.alSourcei(source, AL10.AL_SOURCE_RELATIVE, AL10.AL_FALSE);
            AL10.alSourcefv(source, AL10.AL_POSITION, new float[] {(float) paivapack$at.x, (float) paivapack$at.y, (float) paivapack$at.z});
            paivapack$centered = false;
        }
    }
}
