package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.performance.Startup;
import net.minecraft.CrashReport;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ao abrir, o jogo examina o computador inteiro só para ensaiar um relatório de erro. A reserva de memória continua na hora; o ensaio vai para depois. */
@Mixin(CrashReport.class)
abstract class CrashReportMixin {

    // Sem exigir: se outro mod já mudou isto, o jogo só abre no tempo normal
    @Inject(method = "preload", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/MemoryReserve;allocate()V", shift = At.Shift.AFTER), cancellable = true, require = 0)
    private static void paivapack$later(CallbackInfo ci) {
        if (!Startup.fast()) return;
        Startup.later();
        ci.cancel();
    }
}
