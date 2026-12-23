package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.performance.Performance;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.platform.FramerateLimitTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FramerateLimitTracker.class)
abstract class FramerateMixin {

    @ModifyReturnValue(method = "getFramerateLimit", at = @At("RETURN"))
    private int paivapack$background(int limit) { return Performance.limitFps(limit); }
}
