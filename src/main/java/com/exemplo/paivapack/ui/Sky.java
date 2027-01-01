package com.exemplo.paivapack.ui;

import com.exemplo.paivapack.core.Ease;
import com.exemplo.paivapack.performance.Startup;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.slf4j.LoggerFactory;

/**
 * O céu do PaivaSky atrás dos menus do jogo: as ilhas do site, já iluminadas, em cinco imagens. Mover uma imagem pronta custa bem menos do
 * que desenhar a ilha, e dentro de um mundo elas saem da memória.
 */
final class Sky {
    /** De que cor é a noite onde a imagem ainda não chegou. */
    static final int NIGHT = 0xFF150C29;
    /** Quanto as ilhas andam para longe do mouse e quanto flutuam, em uma tela de 1080 pontos de altura. */
    private static final float LEAN = 14;
    private static final float FLOAT = 7;

    /** Lugar e altura em fração da tela; depth diz quanto ela se mexe, e from em que ponto do carregamento ela chega. */
    private enum Piece {
        NIGHT("ceu", 0.5F, 0.5F, 1, 0, 0), DUNGEON("dungeon", 0.455F, 0.3F, 0.175F, 0.35F, 0.3F), MARKET("mercado", 0.585F, 0.17F, 0.12F, 0.22F, 0.45F),
        FISHING("pesca", 0.925F, 0.56F, 0.135F, 0.28F, 0.6F), HOME("inicio", 0.735F, 0.49F, 0.7F, 1, 0.05F);

        final Identifier id;
        final String file;
        final float x;
        final float y;
        final float tall;
        final float depth;
        final float from;
        int w;
        int h;
        /** Quanto já apareceu desde que a imagem chegou. */
        float shown;
        boolean asked;

        Piece(String file, float x, float y, float tall, float depth, float from) {
            this.file = file;
            this.x = x;
            this.y = y;
            this.tall = tall;
            this.depth = depth;
            this.from = from;
            id = Identifier.fromNamespaceAndPath("paivapack", "menu/" + file);
        }
    }

    private static final Piece[] PIECES = Piece.values();
    private static long last;
    private static float leanX;
    private static float leanY;
    /** Muda quando as imagens são soltas: uma que ainda estava sendo lida não entra mais. */
    private static int round;

    private Sky() { }

    /** @param part quanto do jogo já carregou, de 0 a 1 @param islands se as ilhas aparecem ou só o céu */
    static void draw(GuiGraphicsExtractor g, float part, float alpha, boolean islands) {
        var mc = Minecraft.getInstance();
        var window = mc.getWindow();
        float w = window.getWidth();
        float h = window.getHeight();
        float gui = window.getGuiScale();
        long now = System.nanoTime();
        float seconds = Math.min(0.1F, (now - last) / 1e9F);
        last = now;
        boolean still = Startup.config().lightVideo;
        leanX = still ? 0 : Ease.follow(leanX, side(mc.mouseHandler.xpos() / Math.max(1, window.getScreenWidth())), seconds, 3);
        leanY = still ? 0 : Ease.follow(leanY, side(mc.mouseHandler.ypos() / Math.max(1, window.getScreenHeight())), seconds, 3);
        double time = still ? 0 : now / 1e9;
        if (Piece.NIGHT.shown < 1) g.fill(0, 0, g.guiWidth(), g.guiHeight(), Math.round(255 * alpha) << 24 | NIGHT & 0xFFFFFF);
        for (Piece p : PIECES) {
            if (p != Piece.NIGHT && !islands) break;
            if (!ready(p)) continue;
            p.shown = Math.min(1, p.shown + seconds * 2.5F);
            float in = p == Piece.NIGHT ? 1 : Ease.expoOut((part - p.from) / (1 - p.from) * 0.7F);
            if (part >= 1) in = 1;
            float seen = alpha * p.shown * in;
            if (seen <= 0.004F) continue;
            float tall = p == Piece.NIGHT ? Math.max(h, w * p.h / p.w) : Math.min(h * p.tall, w * 0.4F * p.tall / Piece.HOME.tall * 900 / 791);
            float move = p.depth * h / 1080;
            float x = p.x * w - leanX * LEAN * move;
            // Na tela muito larga sobra céu: corta embaixo, e a lua fica inteira
            float y = (p == Piece.NIGHT ? tall / 2 : p.y * h) - leanY * LEAN * 0.6F * move + (float) Math.sin(time * 0.55 + p.ordinal() * 1.9) * FLOAT * move + (1 - in) * 70 * h / 1080;
            float size = tall / p.h / gui;
            g.pose().pushMatrix();
            g.pose().translate(x / gui - p.w * size / 2, y / gui - p.h * size / 2);
            g.pose().scale(size);
            g.blit(RenderPipelines.GUI_TEXTURED, p.id, 0, 0, 0F, 0F, p.w, p.h, p.w, p.h, Math.round(255 * seen) << 24 | 0xFFFFFF);
            g.pose().popMatrix();
        }
    }

    private static float side(double at) { return (float) Math.clamp(at * 2 - 1, -1, 1); }

    private static boolean ready(Piece p) {
        if (p.asked) return p.w > 0;
        p.asked = true;
        int mine = round;
        Util.ioPool().execute(() -> {
            try (InputStream in = Sky.class.getResourceAsStream("/assets/paivapack/textures/menu/" + p.file + ".png")) {
                if (in == null) throw new IOException("não está no mod");
                NativeImage image = NativeImage.read(in);
                Minecraft.getInstance().execute(() -> put(p, image, mine));
            } catch (IOException e) {
                LoggerFactory.getLogger("PaivaPack").warn("Não consegui ler o céu do menu: {}", p.file, e); // o menu fica só com a cor da noite
            }
        });
        return false;
    }

    private static void put(Piece p, NativeImage image, int mine) {
        if (mine != round) {
            image.close();
            return;
        }
        int w = image.getWidth();
        int h = image.getHeight();
        Minecraft.getInstance().getTextureManager().register(p.id, new Picture(p.file, image));
        p.w = w;
        p.h = h;
        p.shown = 0;
    }

    /** Dentro de um mundo o céu não aparece: a memória volta para o jogo. */
    static void drop() {
        round++;
        for (Piece p : PIECES) {
            if (p.w > 0) Minecraft.getInstance().getTextureManager().release(p.id);
            p.w = p.h = 0;
            p.shown = 0;
            p.asked = false;
        }
    }

    /** Para os testes: quantas imagens estão na memória. */
    static int kept() {
        int all = 0;
        for (Piece p : PIECES) if (p.w > 0) all++;
        return all;
    }

    /** Uma imagem que fica lisa em qualquer tamanho. Depois de ir para a placa de vídeo, a cópia da memória é solta. */
    private static final class Picture extends DynamicTexture {
        Picture(String name, NativeImage image) {
            super(() -> "PaivaSky " + name, image);
            sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
            image.close();
        }
    }
}
