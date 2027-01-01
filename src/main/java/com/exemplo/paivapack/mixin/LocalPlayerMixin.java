package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.inventory.Protect;
import com.exemplo.paivapack.inventory.SlotLocks;
import com.exemplo.paivapack.ui.FindScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Um item protegido, ou em um espaço trancado, não cai com a tecla de largar. A placa de pesquisa do Bazar e da AH dá lugar à busca do mod. */
@Mixin(LocalPlayer.class)
abstract class LocalPlayerMixin {

    @Inject(method = "drop", at = @At("HEAD"), cancellable = true)
    private void paivapack$keep(boolean all, CallbackInfoReturnable<Boolean> cir) {
        if (Protect.keepsHeld() || SlotLocks.keepsHeld()) cir.setReturnValue(false);
    }

    /** O Fabric não tem evento para trocar uma tela antes de ela abrir; depois, a placa já teria respondido ao servidor. */
    @ModifyArg(method = "openTextEdit", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"))
    private Screen paivapack$find(Screen sign) { return FindScreen.instead(sign); }
}
