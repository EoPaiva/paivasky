package com.exemplo.paivapack.performance;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.util.Optional;
import net.minecraft.client.renderer.RenderPipelines;

/**
 * Desenha só o mundo em uma tela menor e estica o resultado. A mão, os painéis e os menus continuam nítidos. É o que mais alivia uma placa de
 * vídeo fraca: com metade da largura e da altura, ela pinta um quarto dos pontos.
 */
public final class WorldScale {
    private static final float LOW = 0.7F;
    private static final float TINY = 0.5F;
    private static RenderTarget small;
    private static boolean drawing;

    private WorldScale() { }

    private static float scale() {
        Config c = PaivaPack.config();
        return c.tinyWorld ? TINY : c.lowWorld ? LOW : 1;
    }

    /** A tela em que o jogo deve desenhar agora. */
    public static RenderTarget target(RenderTarget real) { return drawing ? small : real; }

    /** @param world desenha o mundo; @param real a tela de verdade */
    public static void draw(RenderTarget real, Runnable world) {
        float scale = scale();
        if (scale == 1) {
            if (small != null) { // desligou: a memória da tela menor volta para o jogo
                small.destroyBuffers();
                small = null;
            }
            world.run();
            return;
        }
        int width = Math.max(1, Math.round(real.width * scale));
        int height = Math.max(1, Math.round(real.height * scale));
        if (small == null) small = new TextureTarget("PaivaPack mundo", width, height, true, GpuFormat.RGBA8_UNORM);
        else if (small.width != width || small.height != height) small.resize(width, height);
        drawing = true;
        try {
            world.run();
        } finally {
            drawing = false;
        }
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "PaivaPack mundo", real.getColorTextureView(), Optional.empty())) {
            pass.setPipeline(RenderPipelines.TRACY_BLIT); // copia sem misturar com o que havia
            RenderSystem.bindDefaultUniforms(pass);
            pass.bindTexture("InSampler", small.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            pass.draw(3, 1, 0, 0);
        }
    }
}
