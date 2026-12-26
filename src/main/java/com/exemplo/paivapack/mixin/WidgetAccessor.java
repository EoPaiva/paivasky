package com.exemplo.paivapack.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** O menu principal desenha os botões do jogo do jeito dele, mas o mouse em cima, a dica e o cursor continuam sendo os do botão. */
@Mixin(AbstractWidget.class)
public interface WidgetAccessor {
    @Accessor("isHovered")
    void paivapack$hovered(boolean value);

    @Invoker("extractTooltipForNextRenderPass")
    void paivapack$tooltip(GuiGraphicsExtractor g, int mouseX, int mouseY);

    @Invoker("handleCursor")
    void paivapack$cursor(GuiGraphicsExtractor g);
}
