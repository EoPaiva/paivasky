package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.world.Lobby;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.ClientClockManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** O céu na hora que o jogador escolheu. O servidor segue no tempo dele. */
@Mixin(ClientClockManager.class)
abstract class ClockMixin {

    @ModifyReturnValue(method = "getTotalTicks", at = @At("RETURN"))
    private long paivapack$hour(long real) { return PaivaPack.config().skyClock && !Lobby.real() ? PaivaPack.config().skyTime : real; }
}
