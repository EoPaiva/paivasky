package com.exemplo.paivapack.paint;

import com.exemplo.paivapack.core.Shelf;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.lwjgl.system.MemoryUtil;

/** Uma única imagem com todas as letras, curvas e sombras já usadas. Com ela, uma tela inteira sai em um só desenho da placa de vídeo. */
public final class Atlas {
    /** Um pedaço da imagem, em fração dela. */
    record Spot(float u0, float v0, float u1, float v1) { }

    private static final int FEW = 24;
    static final Spot NOTHING = new Spot(0, 0, 0, 0);

    private static DynamicTexture texture;
    private static TextureSetup setup;
    private static NativeImage image;
    private static Shelf shelf;
    private static Spot white;
    private static int size;
    private static int generation;
    private static boolean dirty;
    /** Pedaços novos desde o último envio: x, y, largura e altura. Muitos de uma vez vão com a imagem inteira. */
    private static final List<int[]> fresh = new ArrayList<>();
    private static boolean full;

    private Atlas() { }

    /** Muda quando a imagem é refeita: quem guardou um desenho pronto precisa refazê-lo. */
    public static int generation() { return generation; }

    /** Antes de montar qualquer desenho. Telas maiores que 1080p usam letras maiores e uma imagem maior. */
    static void prepare(float scale) {
        int wanted = scale > 1.15F ? 2048 : 1024;
        if (texture != null && wanted == size && !full) return;
        if (texture == null || wanted != size) {
            if (texture != null) texture.close();
            size = wanted;
            image = new NativeImage(size, size, true);
            texture = new DynamicTexture(() -> "PaivaSky", image);
            setup = TextureSetup.singleTexture(texture.getTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            shelf = new Shelf(size);
        } else {
            image.fillRect(0, 0, size, size, 0);
            shelf.clear();
        }
        full = false;
        fresh.clear();
        dirty = true;
        generation++;
        byte[] solid = new byte[16];
        Arrays.fill(solid, (byte) 255);
        Spot s = put(solid, 4, 4);
        float inset = 1.5F / size; // só o miolo, para a borda não clarear
        white = new Spot(s.u0 + inset, s.v0 + inset, s.u1 - inset, s.v1 - inset);
    }

    static Spot white() { return white; }

    /** @param alpha a cobertura de cada ponto, linha por linha */
    static Spot put(byte[] alpha, int w, int h) {
        if (w == 0 || h == 0) return NOTHING;
        if (!shelf.add(w, h)) {
            full = true; // a imagem é limpa no próximo quadro
            return NOTHING;
        }
        int x = shelf.x();
        int y = shelf.y();
        for (int row = 0; row < h; row++) {
            for (int col = 0; col < w; col++) image.setPixelABGR(x + col, y + row, alpha[row * w + col] << 24 | 0xFFFFFF);
        }
        if (fresh.size() < FEW) fresh.add(new int[] {x, y, w, h});
        else dirty = true;
        float s = size;
        return new Spot(x / s, y / s, (x + w) / s, (y + h) / s);
    }

    static TextureSetup texture() {
        if (dirty) texture.upload();
        else for (int[] r : fresh) send(r[0], r[1], r[2], r[3]);
        dirty = false;
        fresh.clear();
        return setup;
    }

    private static void send(int x, int y, int w, int h) {
        ByteBuffer pixels = MemoryUtil.memAlloc(w * h * 4);
        try {
            for (int row = 0; row < h; row++) {
                MemoryUtil.memCopy(image.getPointer() + ((long) (y + row) * size + x) * 4, MemoryUtil.memAddress(pixels) + (long) row * w * 4, w * 4L);
            }
            RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture.getTexture(), pixels, 0, 0, x, y, w, h);
        } finally {
            MemoryUtil.memFree(pixels);
        }
    }
}
