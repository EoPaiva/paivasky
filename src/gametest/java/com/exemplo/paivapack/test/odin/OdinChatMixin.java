package com.exemplo.paivapack.test.odin;

import com.exemplo.paivapack.test.FakeOdin;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatScreen.class)
abstract class OdinChatMixin {
    @Inject(method = "handleChatInput", at = @At("HEAD"), cancellable = true)
    private void odin$hold(String text, boolean remember, CallbackInfo ci) { if (FakeOdin.holdsChat) ci.cancel(); }
}
