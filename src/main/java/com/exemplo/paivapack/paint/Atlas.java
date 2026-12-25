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
    /** Pede para refazer a imagem no próximo quadro. */
    private static boolean full;
    /** O quadro já foi para a tela, e o próximo pode começar com uma imagem nova. */
    private static boolean shown = true;
    private static final long SOON = 60_000_000_000L;
    private static long cleared = System.nanoTime() - SOON;
    private static boolean grown;
    private static int broken;

    private Atlas() { }

    /**
     * Muda quando a imagem é refeita: quem guardou um desenho pronto precisa refazê-lo. Ela só é refeita na primeira vez em que alguém
     * pergunta em um quadro novo; no meio do quadro, quem já mediu ou montou alguma coisa ficaria com letras de uma imagem que não existe mais.
     */
    public static int generation() {
        if (shown) renew();
        return generation;
    }

    /** Quantas vezes algo foi desenhado com letras de uma imagem que já foi limpa. Tem que ser sempre zero. */
    public static int broken() { return broken; }

    static void check(int madeWith) { if (madeWith != generation) broken++; }

    /** Telas maiores que 1080p usam letras maiores e uma imagem maior. */
    private static void renew() {
        shown = false;
        long now = System.nanoTime();
        if (full && texture != null) {
            if (now - cleared < SOON) grown = true; // o que está na tela não cabe: sem crescer, ela seria refeita sem parar
            cleared = now;
        }
        int wanted = (Ink.scale() > 1.15F ? 2048 : 1024) * (grown ? 2 : 1);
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
            full = true;
            return NOTHING;
        }
        if (shelf.crowded()) full = true;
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
        shown = true;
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
