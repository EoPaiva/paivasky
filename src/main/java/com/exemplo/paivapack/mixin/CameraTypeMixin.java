package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.PaivaPack;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.CameraType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** O F5 pula a câmera que olha para o rosto do jogador. */
@Mixin(CameraType.class)
abstract class CameraTypeMixin {

    @ModifyReturnValue(method = "cycle", at = @At("RETURN"))
    private CameraType paivapack$noFront(CameraType next) {
        return next == CameraType.THIRD_PERSON_FRONT && PaivaPack.config().noFrontCamera ? CameraType.FIRST_PERSON : next;
    }
}
