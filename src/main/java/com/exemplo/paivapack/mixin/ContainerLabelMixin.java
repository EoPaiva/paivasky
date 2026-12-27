package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.inventory.ChestLook;
import com.exemplo.paivapack.inventory.StorageBoard;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.GameText;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** O nome da janela, que o jogo escreve em cinza escuro. */
@Mixin({AbstractContainerScreen.class, InventoryScreen.class})
abstract class ContainerLabelMixin {
    @WrapOperation(method = "extractLabels", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V"))
    private void paivapack$name(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int color, boolean shadow, Operation<Void> original, @Share("many") LocalIntRef many) {
        AbstractContainerScreen<?> self = (AbstractContainerScreen<?>) (Object) this;
        if (StorageBoard.on(self)) return; // lá cada página já tem o seu nome
        text = GameText.title(text);
        if (!ChestLook.on(self)) {
            original.call(g, font, text, x, y, color, shadow);
            return;
        }
        boolean first = many.get() == 0;
        many.set(many.get() + 1);
        if (!ChestLook.label(g, self, text, x, y, first)) original.call(g, font, text, x, y, Colors.argb(first ? 0.95 : 0.6, Colors.WHITE), shadow);
    }

    @Inject(method = "extractLabels", at = @At("RETURN"), require = 0)
    private void paivapack$names(GuiGraphicsExtractor g, int mouseX, int mouseY, CallbackInfo ci) {
        if (!StorageBoard.on((AbstractContainerScreen<?>) (Object) this) && ChestLook.on((AbstractContainerScreen<?>) (Object) this)) ChestLook.labels(g);
    }
}
