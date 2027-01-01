package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.ui.Letters;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Todo texto de tela passa por aqui antes de ser desenhado. */
@Mixin(GuiTextRenderState.class)
abstract class GuiTextMixin {
    @ModifyVariable(method = "<init>", require = 0, at = @At(value = "INVOKE", target = "Ljava/lang/Object;<init>()V", shift = At.Shift.AFTER), argsOnly = true)
    private Font paivapack$letter(Font asked) { return Letters.write(asked); }

    @ModifyVariable(method = "<init>", require = 0, at = @At(value = "INVOKE", target = "Ljava/lang/Object;<init>()V", shift = At.Shift.AFTER), argsOnly = true)
    private FormattedCharSequence paivapack$strong(FormattedCharSequence text, @Local(argsOnly = true) Font by) { return Letters.strong(by, text); }

    @ModifyVariable(method = "<init>", require = 0, at = @At(value = "INVOKE", target = "Ljava/lang/Object;<init>()V", shift = At.Shift.AFTER), argsOnly = true, ordinal = 0)
    private boolean paivapack$shadow(boolean asked, @Local(argsOnly = true) Font by) { return Letters.shadow(by, asked); }
}
