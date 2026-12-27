package com.exemplo.paivapack.video;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.client.renderer.RenderPipelines;

/** Traz a imagem do mundo, já pequena, da placa de vídeo. O jogo nunca espera por ela: a cópia chega alguns quadros depois. */
final class FrameGrab implements AutoCloseable {
    private static final int SLOTS = 3;

    final int width;
    final int height;
    private final RenderTarget small;
    private final GpuBuffer[] buffers = new GpuBuffer[SLOTS];
    private final boolean[] busy = new boolean[SLOTS];
    private boolean closed;

    FrameGrab(int width, int height) {
        this.width = width;
        this.height = height;
        small = new TextureTarget("PaivaPack video", width, height, false, GpuFormat.RGBA8_UNORM);
        for (int i = 0; i < SLOTS; i++) buffers[i] = RenderSystem.getDevice().createBuffer(() -> "PaivaPack video", GpuBuffer.USAGE_MAP_READ | GpuBuffer.USAGE_COPY_DST, 4L * width * height);
    }

    /** @param to recebe a imagem quando ela chegar, na thread do desenho @return falso se todas as cópias ainda estão a caminho */
    boolean take(RenderTarget screen, Consumer<java.nio.ByteBuffer> to) {
        int slot = 0;
        while (slot < SLOTS && busy[slot]) slot++;
        if (slot == SLOTS) return false;
        var encoder = RenderSystem.getDevice().createCommandEncoder();
        try (RenderPass pass = encoder.createRenderPass(() -> "PaivaPack video", small.getColorTextureView(), Optional.empty())) {
            pass.setPipeline(RenderPipelines.TRACY_BLIT);
            RenderSystem.bindDefaultUniforms(pass);
            pass.bindTexture("InSampler", screen.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            pass.draw(3, 1, 0, 0);
        }
        int mine = slot;
        busy[mine] = true;
        encoder.copyTextureToBuffer(small.getColorTexture(), buffers[mine], 0, () -> {
            if (!closed) try (GpuBufferSlice.MappedView view = buffers[mine].map(true, false)) {
                to.accept(view.data());
            }
            busy[mine] = false;
            if (closed) buffers[mine].close();
        }, 0);
        return true;
    }

    /** As cópias a caminho são soltas quando chegam. */
    @Override
    public void close() {
        if (closed) return;
        closed = true;
        small.destroyBuffers();
        for (int i = 0; i < SLOTS; i++) if (!busy[i]) buffers[i].close();
    }
}
