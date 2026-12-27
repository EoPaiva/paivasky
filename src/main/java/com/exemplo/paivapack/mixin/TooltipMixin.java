package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.inventory.Untouched;
import com.exemplo.paivapack.inventory.ItemHover;
import com.exemplo.paivapack.inventory.PlainLook;
import com.exemplo.paivapack.inventory.Tooltips;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import org.joml.Vector2i;
import org.spongepowered.asm.mixin.Mixin;

/** Os preços entram no fim da descrição do item, e descrições longas abrem pelo começo e acompanham a roda do mouse. */
@Mixin(GuiGraphicsExtractor.class)
abstract class TooltipMixin {

    @WrapMethod(method = "tooltip")
    private void paivapack$scroll(Font font, List<ClientTooltipComponent> lines, int x, int y, ClientTooltipPositioner positioner, Identifier style,
                                  Operation<Void> original) {
        style = PlainLook.tooltip(style);
        ItemHover.Place p = null;
        if (Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen<?> s && !Untouched.is(s)) {
            Slot slot = ((ContainerScreenAccessor) s).paivapack$hovered();
            ClientTooltipComponent footer = slot == null ? null : Tooltips.footer(slot.getItem());
            if (footer != null) {
                lines = new ArrayList<>(lines);
                lines.add(footer);
            }
            int wide = 0;
            int tall = lines.size() == 1 ? -2 : 0; // a mesma conta do jogo
            for (ClientTooltipComponent line : lines) {
                wide = Math.max(wide, line.getWidth(font));
                tall += line.getHeight(font);
            }
            p = ItemHover.place(s, positioner, x, y, wide, tall);
        }
        if (p == null) {
            original.call(font, lines, x, y, positioner, style);
            return;
        }
        var g = (GuiGraphicsExtractor) (Object) this;
        g.pose().pushMatrix().translate(p.x(), p.y()).scale(p.scale());
        original.call(font, lines, 0, 0, (ClientTooltipPositioner) (sw, sh, mx, my, w, h) -> new Vector2i(0, 0), style);
        g.pose().popMatrix();
        ItemHover.track(g, p, g.guiWidth(), g.guiHeight());
    }
}
