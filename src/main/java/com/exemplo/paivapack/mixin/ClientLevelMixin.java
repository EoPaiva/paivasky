package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.performance.Performance;
import com.exemplo.paivapack.world.BlockChanges;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lê os blocos que o servidor trocou e poupa o que só enfeita. */
@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {

    @Inject(method = "setServerVerifiedBlockState", at = @At("TAIL"))
    private void paivapack$changed(BlockPos pos, BlockState state, int flags, CallbackInfo ci) { BlockChanges.changed(pos, state); }

    /** Fumaça de tocha, gotas e sons de água e lava: o jogo sorteia mais de mil blocos por tick para isso. */
    @Inject(method = "animateTick", at = @At("HEAD"), cancellable = true)
    private void paivapack$noAmbient(CallbackInfo ci) {
        if (PaivaPack.config().noAmbient) ci.cancel();
    }

    @Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true)
    private void paivapack$still(Entity entity, CallbackInfo ci) {
        if (!Performance.still(entity)) return;
        entity.tickCount++; // a idade continua contando: há quem olhe para ela
        ci.cancel();
    }

    /** Aqui, e não em quem cria a partícula: o fogo de artifício usa a que acabou de criar e o jogo fecharia sem ela. */
    @Inject(method = "doAddParticle", at = @At("HEAD"), cancellable = true)
    private void paivapack$drop(ParticleOptions options, boolean anyDistance, boolean always, double x, double y, double z, double dx, double dy, double dz, CallbackInfo ci) {
        if (Performance.drops(options)) ci.cancel();
    }
}
