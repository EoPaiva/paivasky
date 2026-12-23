package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.inventory.ItemHover;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;

/** Descrições longas acompanham a roda do mouse. */
@Mixin(GuiGraphicsExtractor.class)
abstract class TooltipMixin {

    @WrapMethod(method = "tooltip")
    private void paivapack$scroll(Font font, List<ClientTooltipComponent> lines, int x, int y, ClientTooltipPositioner positioner, Identifier style,
                                  Operation<Void> original) {
        int tall = 0;
        for (ClientTooltipComponent line : lines) tall += line.getHeight(font);
        float by = Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen<?> s ? ItemHover.scroll(s, tall) : 0;
        var pose = ((GuiGraphicsExtractor) (Object) this).pose();
        if (by != 0) pose.pushMatrix().translate(0, by);
        original.call(font, lines, x, y, positioner, style);
        if (by != 0) pose.popMatrix();
    }
}
