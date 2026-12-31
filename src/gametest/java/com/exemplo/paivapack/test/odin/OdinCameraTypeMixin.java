package com.exemplo.paivapack.test.odin;

import com.exemplo.paivapack.test.FakeOdin;
import net.minecraft.client.CameraType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CameraType.class)
abstract class OdinCameraTypeMixin {
    @Inject(method = "cycle", at = @At("RETURN"), cancellable = true)
    private void odin$front(CallbackInfoReturnable<CameraType> cir) {
        if (FakeOdin.front && cir.getReturnValue() == CameraType.THIRD_PERSON_FRONT) cir.setReturnValue(CameraType.FIRST_PERSON);
    }
}
