package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.inventory.Untouched;
import com.exemplo.paivapack.inventory.ChestValue;
import com.exemplo.paivapack.inventory.EstimatePanel;
import com.exemplo.paivapack.inventory.ItemSearch;
import com.exemplo.paivapack.inventory.Protect;
import com.exemplo.paivapack.inventory.ReforgeGuard;
import com.exemplo.paivapack.inventory.SlotLocks;
import com.exemplo.paivapack.inventory.SlotMarks;
import com.exemplo.paivapack.inventory.StorageBoard;
import com.exemplo.paivapack.inventory.TerminalGuard;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Depois dos itens e antes do item na mão e da descrição, para não cobrir nenhum dos dois. */
@Mixin(AbstractContainerScreen.class)
abstract class ContainerScreenMixin {

    @Inject(method = "extractSlots", at = @At("TAIL"))
    private void paivapack$highlight(GuiGraphicsExtractor g, int mouseX, int mouseY, CallbackInfo ci) {
        if (Untouched.is((AbstractContainerScreen<?>) (Object) this)) {
            EstimatePanel.hide();
            return;
        }
        EstimatePanel.draw(g, (AbstractContainerScreen<?>) (Object) this);
        ChestValue.draw(g, (AbstractContainerScreen<?>) (Object) this);
        SlotMarks.draw(g, (AbstractContainerScreen<?>) (Object) this);
        Protect.draw(g, (AbstractContainerScreen<?>) (Object) this);
        SlotLocks.draw(g, (AbstractContainerScreen<?>) (Object) this);
        ItemSearch.highlight(g, (AbstractContainerScreen<?>) (Object) this);
    }

    /** Com todas as páginas na tela, nada fica fora da janela: um clique entre elas não joga o item da mão no chão. */
    @ModifyReturnValue(method = "hasClickedOutside", at = @At("RETURN"))
    private boolean paivapack$outside(boolean outside) { return outside && !StorageBoard.on((AbstractContainerScreen<?>) (Object) this); }

    /** O clique segue igual, a não ser que jogue fora um item protegido, mexa em um espaço trancado ou troque a reforge que o próprio jogador escolheu. */
    @Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true)
    private void paivapack$clicked(Slot slot, int id, int button, ContainerInput input, CallbackInfo ci) {
        if (TerminalGuard.keeps((AbstractContainerScreen<?>) (Object) this, slot, button) || Protect.keeps((AbstractContainerScreen<?>) (Object) this, slot, id, button, input) || ReforgeGuard.keeps((AbstractContainerScreen<?>) (Object) this, slot)
                || SlotLocks.keeps((AbstractContainerScreen<?>) (Object) this, slot, button, input) || ChestValue.keeps((AbstractContainerScreen<?>) (Object) this, slot)) {
            ci.cancel();
            return;
        }
        SlotMarks.clicked((AbstractContainerScreen<?>) (Object) this, slot);
    }
}
