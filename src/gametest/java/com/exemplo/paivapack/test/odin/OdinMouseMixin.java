package com.exemplo.paivapack.test.odin;

import com.exemplo.paivapack.test.FakeOdin;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
abstract class OdinMouseMixin {
    @Shadow private double xpos;
    @Shadow private double ypos;
    @Unique private double odin$x;
    @Unique private double odin$y;

    @Inject(method = "grabMouse", at = @At(value = "FIELD", target = "Lnet/minecraft/client/MouseHandler;xpos:D", ordinal = 0, opcode = Opcodes.PUTFIELD))
    private void odin$cache(CallbackInfo ci) {
        odin$x = xpos;
        odin$y = ypos;
    }

    @Inject(method = "releaseMouse", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getWindow()Lcom/mojang/blaze3d/platform/Window;"))
    private void odin$correct(CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (!FakeOdin.cursor || !(mc.gui.screen() instanceof ContainerScreen)) return;
        InputConstants.grabOrReleaseMouse(mc.getWindow(), InputConstants.CURSOR_NORMAL, odin$x, odin$y);
        xpos = odin$x;
        ypos = odin$y;
    }
}
