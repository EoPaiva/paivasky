package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.video.Recorder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** O instante entre o mundo pronto e o primeiro painel. Nenhum evento do Fabric fica aqui, depois da mão e dos efeitos da tela. */
@Mixin(GuiRenderer.class)
abstract class FrameMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void paivapack$frame(CallbackInfo ci) { if (Recorder.recording()) Recorder.frame(Minecraft.getInstance().gameRenderer.mainRenderTarget()); }
}
