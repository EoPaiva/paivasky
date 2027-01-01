package com.exemplo.paivapack.world;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** O contorno brilhante de algo sem desenho: a caixa dele, só na camada do brilho. Segue o Sparkling Mutuals (LGPL-2.1). */
public final class GlowBox {
    private static final Identifier WHITE = Identifier.fromNamespaceAndPath("paivapack", "textures/branco.png");
    /** Os quatro cantos de cada face; cada canto é x, y e z, com 0 para o lado menor. */
    private static final int[][] FACES = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};

    private GlowBox() { }

    public static void submit(EntityRenderState state, PoseStack poses, SubmitNodeCollector out) {
        float half = state.boundingBoxWidth / 2, high = state.boundingBoxHeight;
        int color = state.outlineColor;
        out.submitCustomGeometry(poses, RenderTypes.outline(WHITE), (pose, to) -> {
            for (int[] face : FACES) for (int corner : face)
                to.addVertex(pose, (corner & 1) == 0 ? -half : half, (corner & 2) == 0 ? 0 : high, (corner & 4) == 0 ? -half : half).setColor(color).setUv(0.5F, 0.5F);
        });
    }
}
