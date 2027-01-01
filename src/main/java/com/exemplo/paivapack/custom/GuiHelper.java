package com.exemplo.paivapack.custom;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;
import org.joml.Matrix3x2f;

/** Parte do GuiHelper do Skyblocker 6.11.0 (LGPL-3.0). */
final class GuiHelper {
    private GuiHelper() { }

    static void horizontalGradient(GuiGraphicsExtractor graphics, float startX, float startY, float endX, float endY, int colorStart, int colorEnd) {
        graphics.guiRenderState.addGuiElement(new GuiHorizontalGradientRenderState(RenderPipelines.GUI, TextureSetup.noTexture(), new Matrix3x2f(graphics.pose()), (int) startX, (int) startY,
                (int) endX, (int) endY, colorStart, colorEnd, graphics.scissorStack.peek()));
    }

    static void border(GuiGraphicsExtractor context, int x, int y, int width, int height, int color) {
        context.fill(x, y, x + width, y + 1, color);
        context.fill(x, y + height - 1, x + width, y + height, color);
        context.fill(x, y + 1, x + 1, y + height - 1, color);
        context.fill(x + width - 1, y + 1, x + width, y + height - 1, color);
    }

    static <S> void equipment(GuiGraphicsExtractor graphics, EquipmentLayerRenderer renderer, EquipmentClientInfo.LayerType layer, ResourceKey<EquipmentAsset> asset, Model<S> model, S state, ItemStack stack,
            int x1, int y1, int x2, int y2, float rotation, float scale, float offset) {
        graphics.guiRenderState.addPicturesInPictureState(new GuiEquipmentRenderState<>(renderer, layer, asset, model, state, stack, x1, y1, x2, y2, rotation, scale, offset, graphics.scissorStack.peek()));
    }
}
