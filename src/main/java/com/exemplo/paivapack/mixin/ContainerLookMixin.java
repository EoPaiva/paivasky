package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.inventory.ChestLook;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A textura da janela do baú e do inventário. Com outro mod no lugar dela, a dele é que vale. */
@Mixin({ContainerScreen.class, InventoryScreen.class})
abstract class ContainerLookMixin {
    @WrapWithCondition(method = "extractBackground", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V"))
    private boolean paivapack$window(GuiGraphicsExtractor g, RenderPipeline how, Identifier image, int x, int y, float u, float v, int w, int h, int wide, int tall) {
        return !ChestLook.paint(g, (AbstractContainerScreen<?>) (Object) this, v == 0);
    }
}
