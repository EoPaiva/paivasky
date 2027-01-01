package com.exemplo.paivapack.paint;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Size;
import com.exemplo.paivapack.core.ColorSight;
import com.exemplo.paivapack.core.Tint;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2f;

/**
 * Monta um desenho em pontos reais da tela e o entrega ao jogo inteiro, de uma vez. Um desenho que não mudou pode ser mostrado de novo sem
 * ser remontado. As cores são ARGB.
 */
public final class Ink implements GuiElementRenderState {
    private static final Map<Integer, Atlas.Spot> curves = new HashMap<>();
    private static int curvesGeneration = -1;

    private static final int VEIL = 48;
    private static Atlas.Spot veil;
    private static int veilGeneration = -1;

    private float[] quads = new float[8 * 256];
    private int[] colors = new int[256];
    private int count;
    private float alpha = 1;
    private float strength = 1;
    private Map<Tint, Integer> mine = Map.of();
    private float dx;
    private float dy;
    private float from;
    private float to;
    private float clipLeft = Float.NEGATIVE_INFINITY;
    private float clipTop = Float.NEGATIVE_INFINITY;
    private float clipRight = Float.POSITIVE_INFINITY;
    private float clipBottom = Float.POSITIVE_INFINITY;
    private final Matrix3x2f pose = new Matrix3x2f();
    private ScreenRectangle bounds;
    private ScreenRectangle scissor;

    /** Quanto cresce tudo que foi pensado para 1080 pontos de altura. Nas telas pequenas o texto não encolhe junto. */
    public static float scale() {
        var window = Minecraft.getInstance().getWindow();
        return Math.max(0.8F, Math.min(window.getWidth() / 1920F, window.getHeight() / 1080F));
    }

    /** O mesmo, com o tamanho que o jogador escolheu para esta parte. */
    public static float scale(Size of) { return scale() * (float) PaivaPack.config().size(of); }

    /** Para as telas: maior só até onde o conteúdo ainda cabe, que é a proporção da menor janela. */
    public static float screens() {
        var window = Minecraft.getInstance().getWindow();
        float normal = scale();
        float most = Math.max(normal, Math.min(window.getWidth() / 1067F, window.getHeight() / 600F));
        return Math.min(most, scale(Size.MENUS));
    }

    /** Tudo o que vier fica com a opacidade que o jogador escolheu para esta parte da tela. */
    public Ink start(Size of) {
        start();
        strength = (float) PaivaPack.config().fade(of);
        return this;
    }

    /** As próximas cores saem como foram pedidas, sem a troca do jogador: as amostras de cor precisam disso. */
    public void exact(boolean on) {
        exact = on;
        mine = on ? Map.of() : PaivaPack.config().tints;
    }

    private boolean exact;
    private boolean night;

    /** Os brancos e cinzas saem na escala do menu: a noite roxa no escuro, lavanda no claro. As cores não mudam. */
    public Ink night(boolean on) {
        night = on;
        return this;
    }

    private static final int[] GREYS = {0x00, 0x30, 0x7C, 0x9A, 0xFF};
    private static final int[] NIGHT = {0x0D061C, 0x261548, 0x978ABA, 0xB4A7D6, 0xF1ECFF};

    static int night(int rgb) {
        int grey = rgb & 0xFF;
        if ((rgb >> 16 & 0xFF) != grey || (rgb >> 8 & 0xFF) != grey) return rgb;
        int i = 1;
        while (GREYS[i] < grey) i++;
        return Kit.mix(NIGHT[i - 1], NIGHT[i], (grey - GREYS[i - 1]) / (float) (GREYS[i] - GREYS[i - 1]));
    }

    public Ink start() {
        mine = PaivaPack.config().tints;
        strength = 1;
        Atlas.generation();
        count = 0;
        alpha = 1;
        dx = dy = 0;
        noClip();
        return this;
    }

    public void fade(float value) { alpha = Math.clamp(value, 0, 1); }

    public Ink move(float x, float y) {
        dx = x;
        dy = y;
        return this;
    }

    public void clip(float x, float y, float w, float h) {
        clipLeft = x;
        clipTop = y;
        clipRight = x + w;
        clipBottom = y + h;
    }

    public void noClip() {
        clipLeft = clipTop = Float.NEGATIVE_INFINITY;
        clipRight = clipBottom = Float.POSITIVE_INFINITY;
    }

    public boolean isEmpty() { return count == 0; }

    /** Onde guardar a próxima peça. */
    private int room() {
        if (count == colors.length) {
            colors = Arrays.copyOf(colors, count * 2);
            quads = Arrays.copyOf(quads, quads.length * 2);
        }
        return count * 8;
    }

    private void quad(float x0, float y0, float x1, float y1, Atlas.Spot s, int argb) { quad(x0, y0, x1, y1, s.u0(), s.v0(), s.u1(), s.v1(), argb); }

    private void quad(float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, int argb) {
        x0 += dx;
        x1 += dx;
        y0 += dy;
        y1 += dy;
        if (x0 >= clipRight || x1 <= clipLeft || y0 >= clipBottom || y1 <= clipTop) return;
        int a = Math.round((argb >>> 24) * alpha * strength);
        if (a <= 0) return;
        float du = (u1 - u0) / (x1 - x0);
        float dv = (v1 - v0) / (y1 - y0);
        if (x0 < clipLeft) {
            u0 += (clipLeft - x0) * du;
            x0 = clipLeft;
        }
        if (x1 > clipRight) {
            u1 -= (x1 - clipRight) * du;
            x1 = clipRight;
        }
        if (y0 < clipTop) {
            v0 += (clipTop - y0) * dv;
            y0 = clipTop;
        }
        if (y1 > clipBottom) {
            v1 -= (y1 - clipBottom) * dv;
            y1 = clipBottom;
        }
        int i = room();
        quads[i] = x0;
        quads[i + 1] = y0;
        quads[i + 2] = x1;
        quads[i + 3] = y1;
        quads[i + 4] = u0;
        quads[i + 5] = v0;
        quads[i + 6] = u1;
        quads[i + 7] = v1;
        colors[count++] = a << 24 | tinted(argb);
    }

    /** A cor que o jogador escolheu vale mais do que a troca para daltônicos. */
    private int tinted(int argb) {
        int own = mine.isEmpty() ? argb : Tint.apply(mine, argb);
        return own != argb ? own & 0xFFFFFF : exact ? argb & 0xFFFFFF : see(night ? night(argb & 0xFFFFFF) : argb & 0xFFFFFF);
    }

    /** Uma cor do mod do jeito que este jogador separa das outras. */
    public static int see(int rgb) { return ColorSight.of(PaivaPack.config()).see(rgb); }

    public void rect(float x, float y, float w, float h, int argb) {
        if (w > 0 && h > 0) quad(x, y, x + w, y + h, Atlas.white(), argb);
    }

    /** Cantos em curva de verdade, na medida exata da tela. */
    public void round(float left, float top, float width, float height, float radius, int argb) {
        // Medidas inteiras: com frações, as peças se sobrepõem e a emenda aparece
        int x = Math.round(left);
        int y = Math.round(top);
        int w = Math.round(left + width) - x;
        int h = Math.round(top + height) - y;
        int r = Math.min(Math.round(radius), Math.min(w, h) / 2);
        if (r <= 0) {
            rect(x, y, w, h, argb);
            return;
        }
        corners(x, y, w, h, r, curve(r, 0), argb);
        rect(x + r, y, w - 2 * r, r, argb);
        rect(x, y + r, w, h - 2 * r, argb);
        rect(x + r, y + h - r, w - 2 * r, r, argb);
    }

    /** Só o contorno. */
    public void ring(float left, float top, float width, float height, float radius, int thick, int argb) { ring(left, top, width, height, radius, thick, argb, 0, 0); }

    /** O contorno aberto no alto, de um ponto a outro, para um título ficar nele. */
    public void ring(float left, float top, float width, float height, float radius, int thick, int argb, float open, float close) {
        int x = Math.round(left);
        int y = Math.round(top);
        int w = Math.round(left + width) - x;
        int h = Math.round(top + height) - y;
        int r = Math.min(Math.round(radius), Math.min(w, h) / 2);
        corners(x, y, w, h, r, curve(r, thick), argb);
        if (close > open) {
            int a = Math.clamp(Math.round(open), x + r, x + w - r), b = Math.clamp(Math.round(close), x + r, x + w - r);
            rect(x + r, y, a - x - r, thick, argb);
            rect(b, y, x + w - r - b, thick, argb);
        } else {
            rect(x + r, y, w - 2 * r, thick, argb);
        }
        rect(x + r, y + h - thick, w - 2 * r, thick, argb);
        rect(x, y + r, thick, h - 2 * r, argb);
        rect(x + w - thick, y + r, thick, h - 2 * r, argb);
    }

    private void corners(float x, float y, float w, float h, int r, Atlas.Spot s, int argb) {
        quad(x, y, x + r, y + r, s.u0(), s.v0(), s.u1(), s.v1(), argb);
        quad(x + w - r, y, x + w, y + r, s.u1(), s.v0(), s.u0(), s.v1(), argb);
        quad(x, y + h - r, x + r, y + h, s.u0(), s.v1(), s.u1(), s.v0(), argb);
        quad(x + w - r, y + h - r, x + w, y + h, s.u1(), s.v1(), s.u0(), s.v0(), argb);
    }

    /** O canto de cima à esquerda; os outros são ele espelhado. */
    private static Atlas.Spot curve(int r, int thick) {
        if (curvesGeneration != Atlas.generation()) {
            curves.clear();
            curvesGeneration = Atlas.generation();
        }
        return curves.computeIfAbsent(r << 8 | thick, k -> {
            byte[] alpha = new byte[r * r];
            for (int y = 0; y < r; y++) {
                for (int x = 0; x < r; x++) {
                    double d = Math.hypot(r - x - 0.5, r - y - 0.5);
                    double cover = Math.clamp(r - d + 0.5, 0, 1);
                    if (thick > 0) cover *= Math.clamp(d - (r - thick) + 0.5, 0, 1);
                    alpha[y * r + x] = (byte) Math.round(cover * 255);
                }
            }
            return Atlas.put(alpha, r, r);
        });
    }

    /** Um segmento em qualquer direção, com as pontas retas. */
    /** Um escuro sem borda: some para a direita e para cima. */
    public void veil(float x, float y, float w, float h, float soft, int argb) {
        if (veilGeneration != Atlas.generation()) {
            veilGeneration = Atlas.generation();
            byte[] alpha = new byte[VEIL * VEIL];
            for (int row = 0; row < VEIL; row++) {
                for (int col = 0; col < VEIL; col++) alpha[row * VEIL + col] = (byte) Math.round(255 * soft(1 - col / (VEIL - 1F)) * soft(row / (VEIL - 1F)));
            }
            veil = Atlas.put(alpha, VEIL, VEIL);
        }
        float half = (veil.u1() - veil.u0()) / VEIL / 2; // do meio do primeiro ponto ao meio do último: os vizinhos na imagem não vazam
        float u0 = veil.u0() + half;
        float v0 = veil.v0() + half;
        float u1 = veil.u1() - half;
        float v1 = veil.v1() - half;
        float right = x + w - soft;
        quad(x, y + soft, right, y + h, Atlas.white(), argb);
        quad(right, y + soft, x + w, y + h, u0, v1, u1, v1, argb);
        quad(x, y, right, y + soft, u0, v0, u0, v1, argb);
        quad(right, y, x + w, y + soft, u0, v0, u1, v1, argb);
    }

    private static float soft(float t) { return t * t * (3 - 2 * t); }

    /** Um traço em qualquer direção, com a borda suave. É uma peça só, qualquer que seja o tamanho. */
    public void line(float x0, float y0, float x1, float y1, float thick, int argb) {
        int a = Math.round((argb >>> 24) * alpha * strength);
        if (a <= 0) return;
        x0 += dx;
        x1 += dx;
        y0 += dy;
        y1 += dy;
        float lx = x1 - x0;
        float ly = y1 - y0;
        // O pedaço do traço que cai dentro do recorte, de 0 a 1
        from = 0;
        to = 1;
        if (!cut(-lx, x0 - clipLeft) || !cut(lx, clipRight - x0) || !cut(-ly, y0 - clipTop) || !cut(ly, clipBottom - y0)) return;
        int i = room();
        quads[i] = x0 + lx * from;
        quads[i + 1] = y0 + ly * from;
        quads[i + 2] = x0 + lx * to;
        quads[i + 3] = y0 + ly * to;
        quads[i + 4] = Float.NaN; // marca que é um traço, e não um retângulo
        quads[i + 5] = thick;
        colors[count++] = a << 24 | tinted(argb);
    }

    private boolean cut(float step, float space) {
        if (step == 0) return space >= 0;
        float at = space / step;
        if (step < 0) from = Math.max(from, at);
        else to = Math.min(to, at);
        return from < to;
    }

    private static void stroke(VertexConsumer out, Matrix3x2f pose, float x0, float y0, float x1, float y1, float thick, int color) {
        float length = Math.max(0.001F, (float) Math.hypot(x1 - x0, y1 - y0));
        float nx = -(y1 - y0) / length;
        float ny = (x1 - x0) / length;
        float in = Math.max(0, thick / 2 - 0.5F);
        float edge = thick / 2 + 0.5F;
        int clear = color & 0xFFFFFF;
        Atlas.Spot s = Atlas.white();
        float u = (s.u0() + s.u1()) / 2;
        float v = (s.v0() + s.v1()) / 2;
        float[] side = {-edge, -in, in, edge};
        for (int i = 0; i < 3; i++) {
            if (side[i] == side[i + 1]) continue;
            int c0 = i == 0 ? clear : color;
            int c1 = i == 2 ? clear : color;
            out.addVertexWith2DPose(pose, x0 + nx * side[i], y0 + ny * side[i]).setUv(u, v).setColor(c0);
            out.addVertexWith2DPose(pose, x0 + nx * side[i + 1], y0 + ny * side[i + 1]).setUv(u, v).setColor(c1);
            out.addVertexWith2DPose(pose, x1 + nx * side[i + 1], y1 + ny * side[i + 1]).setUv(u, v).setColor(c1);
            out.addVertexWith2DPose(pose, x1 + nx * side[i], y1 + ny * side[i]).setUv(u, v).setColor(c0);
        }
    }

    private static int paint(char code, int now, int first) {
        int rgb = Colors.code(code);
        return rgb >= 0 ? first & 0xFF000000 | rgb : code == 'r' || code == 'R' ? first : now;
    }

    /** Entende os códigos de cor e negrito do jogo no meio do texto. @return onde o texto termina */
    public float text(Type first, String text, float x, float baseline, int color) {
        Atlas.check(first.madeWith());
        float at = x;
        int bottom = Math.round(baseline);
        Type type = first;
        int argb = color;
        for (int i = 0; i < text.length(); i++) {
            if (Type.code(text, i)) {
                char mark = text.charAt(++i);
                type = first.after(mark, type);
                argb = paint(mark, argb, color);
                continue;
            }
            int code = text.codePointAt(i);
            if (code > 0xFFFF) i++;
            Type.Glyph whole = type.glyph(code, 0);
            float exact = at + type.inset(code, whole);
            int left = (int) Math.floor(exact);
            int step = type.steps() == 1 ? 0 : (int) ((exact - left) * type.steps());
            if (type.steps() == 1) left = Math.round(exact);
            Type.Glyph g = step == 0 ? whole : type.glyph(code, step);
            if (g.w() > 0) quad(left + g.left(), bottom - g.top(), left + g.left() + g.w(), bottom - g.top() + g.h(), g.spot(), argb);
            at += type.step(code, whole);
        }
        return at;
    }

    private double shade = -1;

    /** A sombra das próximas letras, de 0 a 1; negativo volta à das opções. */
    public void shade(double strength) { shade = strength; }

    /** Texto por cima do jogo: primeiro as sombras de todas as letras, depois as letras. */
    public float shaded(Type first, String text, float x, float baseline, int argb) {
        Atlas.check(first.madeWith());
        float at = x;
        int bottom = Math.round(baseline);
        int shade = Math.round((argb >>> 24) * (float) (this.shade < 0 ? PaivaPack.config().textShadow : this.shade)) << 24;
        if (shade == 0) return text(first, text, x, baseline, argb);
        Type type = first;
        for (int i = 0; i < text.length(); i++) {
            if (Type.code(text, i)) {
                type = first.after(text.charAt(++i), type);
                continue;
            }
            int code = text.codePointAt(i);
            if (code > 0xFFFF) i++;
            Type.Glyph g = type.shadow(code);
            int left = Math.round(at + type.inset(code, g));
            if (g.w() > 0) quad(left + g.left(), bottom - g.top(), left + g.left() + g.w(), bottom - g.top() + g.h(), g.spot(), shade);
            at += type.step(code, g);
        }
        return text(first, text, x, baseline, argb);
    }

    public void dot(float x, float y, float size, int argb) { quad(x, y, x + size, y + size, Atlas.white(), argb); }

    /** Mostra neste quadro. Pode ser repetido enquanto o desenho servir. */
    public void show(GuiGraphicsExtractor g) { show(g, null); }

    /** @param inside o que fica fora deste quadro não aparece, mesmo com o desenho girado; em pontos da interface do jogo, ou nulo */
    public void show(GuiGraphicsExtractor g, ScreenRectangle inside) {
        if (count == 0) return;
        float unit = 1F / Minecraft.getInstance().getWindow().getGuiScale();
        g.pose().get(pose).scale(unit);
        bounds = new ScreenRectangle(0, 0, g.guiWidth(), g.guiHeight());
        scissor = inside;
        g.guiRenderState.addGuiElement(this);
    }

    @Override
    public void buildVertices(VertexConsumer out) {
        for (int q = 0; q < count; q++) {
            int i = q * 8;
            int c = colors[q];
            if (Float.isNaN(quads[i + 4])) {
                stroke(out, pose, quads[i], quads[i + 1], quads[i + 2], quads[i + 3], quads[i + 5], c);
                continue;
            }
            out.addVertexWith2DPose(pose, quads[i], quads[i + 1]).setUv(quads[i + 4], quads[i + 5]).setColor(c);
            out.addVertexWith2DPose(pose, quads[i], quads[i + 3]).setUv(quads[i + 4], quads[i + 7]).setColor(c);
            out.addVertexWith2DPose(pose, quads[i + 2], quads[i + 3]).setUv(quads[i + 6], quads[i + 7]).setColor(c);
            out.addVertexWith2DPose(pose, quads[i + 2], quads[i + 1]).setUv(quads[i + 6], quads[i + 5]).setColor(c);
        }
    }

    @Override
    public RenderPipeline pipeline() { return RenderPipelines.GUI_TEXTURED; }

    @Override
    public TextureSetup textureSetup() { return Atlas.texture(); }

    @Override
    public ScreenRectangle scissorArea() { return scissor; }

    @Override
    public ScreenRectangle bounds() { return bounds; }
}
